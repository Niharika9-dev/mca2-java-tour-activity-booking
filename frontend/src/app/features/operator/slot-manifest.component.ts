import { Component, DestroyRef, HostListener, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize, map, switchMap, tap } from 'rxjs/operators';
import { ScheduleStatus } from '../../core/models/booking.models';
import { ManifestRow, OperatorAdminService, SlotManifest } from '../../core/services/operator-admin.service';
import { formatSlotDate, formatSlotTime, isoDateOffset } from '../../core/utils/date.utils';
import { BookingChatComponent } from '../../shared/booking-chat/booking-chat.component';
import { InrPipe } from '../../shared/pipes/inr.pipe';

const STATUS_OPTIONS: { value: ScheduleStatus; label: string; hint: string }[] = [
  { value: 'OPEN', label: 'Open', hint: 'Accepting new bookings.' },
  { value: 'FULL', label: 'Full', hint: 'Stop new bookings for this slot.' },
  { value: 'RESCHEDULED', label: 'Rescheduled', hint: 'Move the trip; travelers are notified of the new date/time.' },
  { value: 'COMPLETED', label: 'Completed', hint: 'Trip finished — confirmed bookings are marked completed.' },
  { value: 'CANCELLED', label: 'Cancelled', hint: 'Cancels every booking on this slot and notifies travelers.' }
];
const TERMINAL: ScheduleStatus[] = ['COMPLETED', 'CANCELLED'];

@Component({
  selector: 'app-slot-manifest',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, ReactiveFormsModule, RouterLink, InrPipe, BookingChatComponent],
  templateUrl: './slot-manifest.component.html',
  styleUrls: ['./slot-manifest.component.css']
})
export class SlotManifestComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly svc = inject(OperatorAdminService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly statusOptions = STATUS_OPTIONS;
  readonly minDate = isoDateOffset(1);
  readonly printedAt = new Date();

  loading = true;
  manifest: SlotManifest | null = null;
  selectedRow: ManifestRow | null = null;

  saving = false;
  statusError = '';
  confirmTerminal = false;
  toast = '';
  private toastTimer?: ReturnType<typeof setTimeout>;

  readonly statusForm = this.fb.nonNullable.group({
    scheduleStatus: this.fb.nonNullable.control<ScheduleStatus>('OPEN', Validators.required),
    newSlotDate: [''],
    newStartTime: [''],
    noteToTravelers: ['', Validators.maxLength(500)]
  });

  constructor() {
    this.route.paramMap
      .pipe(
        map(p => Number(p.get('id'))),
        tap(() => (this.loading = true)),
        switchMap(id => this.svc.getManifest(id)),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(m => {
        const statusChanged = m?.schedule.scheduleStatus !== this.manifest?.schedule.scheduleStatus;
        this.manifest = m;
        this.loading = false;
        if (m && statusChanged) {
          this.statusForm.reset({ scheduleStatus: m.schedule.scheduleStatus, newSlotDate: '', newStartTime: m.schedule.startTime, noteToTravelers: '' });
          const ctrl = this.statusForm.controls.scheduleStatus;
          if (TERMINAL.includes(m.schedule.scheduleStatus)) {
            ctrl.disable({ emitEvent: false });
          } else {
            ctrl.enable({ emitEvent: false });
          }
        }
        if (this.selectedRow) {
          this.selectedRow = m?.rows.find(r => r.booking.bookingId === this.selectedRow!.booking.bookingId) ?? null;
        }
      });

    this.statusForm.controls.scheduleStatus.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(status => {
      const date = this.statusForm.controls.newSlotDate;
      const time = this.statusForm.controls.newStartTime;
      if (status === 'RESCHEDULED') {
        date.setValidators(Validators.required);
        time.setValidators(Validators.required);
      } else {
        date.clearValidators();
        time.clearValidators();
      }
      date.updateValueAndValidity();
      time.updateValueAndValidity();
      this.statusError = '';
    });

    this.destroyRef.onDestroy(() => clearTimeout(this.toastTimer));
  }

  get isTerminal(): boolean {
    return !!this.manifest && TERMINAL.includes(this.manifest.schedule.scheduleStatus);
  }

  get selectedStatus(): ScheduleStatus {
    return this.statusForm.controls.scheduleStatus.value;
  }

  get statusHint(): string {
    return STATUS_OPTIONS.find(o => o.value === this.selectedStatus)?.hint ?? '';
  }

  get statusDirty(): boolean {
    return !!this.manifest && this.selectedStatus !== this.manifest.schedule.scheduleStatus;
  }

  get occupancyPct(): number {
    const s = this.manifest?.schedule;
    return s?.maxCapacity ? Math.min(100, Math.round((s.bookedSeats / s.maxCapacity) * 100)) : 0;
  }

  isOptionDisabled(value: ScheduleStatus): boolean {
    const s = this.manifest?.schedule;
    return !!s && value === 'OPEN' && s.bookedSeats >= s.maxCapacity && s.scheduleStatus !== 'OPEN';
  }

  requestStatusChange(): void {
    if (!this.manifest || !this.statusDirty || this.statusForm.invalid) {
      this.statusForm.markAllAsTouched();
      return;
    }
    if (TERMINAL.includes(this.selectedStatus)) {
      this.confirmTerminal = true;
      return;
    }
    this.applyStatus();
  }

  applyStatus(): void {
    if (!this.manifest) return;
    const { scheduleStatus, newSlotDate, newStartTime, noteToTravelers } = this.statusForm.getRawValue();
    this.saving = true;
    this.statusError = '';
    this.svc
      .updateScheduleStatus(this.manifest.schedule.scheduleId, {
        scheduleStatus,
        newSlotDate: scheduleStatus === 'RESCHEDULED' ? newSlotDate : undefined,
        newStartTime: scheduleStatus === 'RESCHEDULED' ? newStartTime : undefined,
        noteToTravelers: noteToTravelers || undefined
      })
      .pipe(finalize(() => (this.saving = false)))
      .subscribe({
        next: s => {
          this.confirmTerminal = false;
          this.showToast(`Trip status updated to ${s.scheduleStatus}.`);
        },
        error: err => {
          this.confirmTerminal = false;
          this.statusError = err?.error?.message ?? err?.message ?? 'Could not update status.';
        }
      });
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.confirmTerminal && !this.saving) this.confirmTerminal = false;
    else this.selectedRow = null;
  }

  openThread(row: ManifestRow): void {
    this.selectedRow = this.selectedRow?.booking.bookingId === row.booking.bookingId ? null : row;
  }

  print(): void {
    window.print();
  }

  fmtDate(iso: string): string {
    return formatSlotDate(iso, true);
  }

  fmtTime(t: string): string {
    return formatSlotTime(t);
  }

  telHref(phone: string): string {
    return `tel:${phone.replace(/\s+/g, '')}`;
  }

  trackRow(_: number, r: ManifestRow): number {
    return r.booking.bookingId;
  }

  private showToast(message: string): void {
    this.toast = message;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => (this.toast = ''), 3500);
  }
}
