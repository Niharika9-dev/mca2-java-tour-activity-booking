import { Component, DestroyRef, HostListener, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { finalize, map, switchMap, tap } from 'rxjs/operators';
import { ActivitySchedule, Booking, PaymentMode } from '../../core/models/booking.models';
import { AuthService } from '../../core/services/auth.service';
import { CATEGORY_META, TourBookingService, TourDetail } from '../../core/services/tour-booking.service';
import { formatSlotDate, formatSlotTime } from '../../core/utils/date.utils';
import { InrPipe } from '../../shared/pipes/inr.pipe';

interface DateGroup {
  date: string;
  slots: ActivitySchedule[];
  seatsLeft: number;
  minPrice: number;
}

const MAX_NOTES = 300;

@Component({
  selector: 'app-tour-detail',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, ReactiveFormsModule, RouterLink, InrPipe],
  templateUrl: './tour-detail.component.html',
  styleUrls: ['./tour-detail.component.css']
})
export class TourDetailComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly svc = inject(TourBookingService);
  private readonly destroyRef = inject(DestroyRef);
  readonly auth = inject(AuthService);

  readonly categoryMeta = CATEGORY_META;
  readonly maxNotes = MAX_NOTES;
  readonly paymentModes: { value: PaymentMode; label: string; hint: string; icon: string }[] = [
    { value: 'UPI', label: 'UPI', hint: 'GPay, PhonePe, Paytm', icon: '📱' },
    { value: 'CARD', label: 'Card', hint: 'Debit / Credit / RuPay', icon: '💳' },
    { value: 'NETBANKING', label: 'Net Banking', hint: 'All major Indian banks', icon: '🏦' }
  ];

  loading = true;
  detail: TourDetail | null = null;
  dateGroups: DateGroup[] = [];
  selectedDate: string | null = null;
  selectedScheduleId: number | null = null;

  submitting = false;
  errorMsg = '';
  confirmation: { booking: Booking; paymentMode: PaymentMode; startTime: string } | null = null;
  copied = false;

  private schedules: ActivitySchedule[] = [];

  private readonly seatsValidator: ValidatorFn = (c: AbstractControl): ValidationErrors | null => {
    const value = Number(c.value);
    if (!Number.isInteger(value)) return { integer: true };
    const remaining = this.remainingSeats;
    return this.selectedSlot && value > remaining ? { exceedsSeats: { remaining } } : null;
  };

  readonly form = this.fb.nonNullable.group({
    participantCount: [1, [Validators.required, Validators.min(1), this.seatsValidator]],
    specialNotes: ['', Validators.maxLength(MAX_NOTES)],
    paymentMode: this.fb.nonNullable.control<PaymentMode>('UPI', Validators.required)
  });

  constructor() {
    this.route.paramMap
      .pipe(
        map(p => Number(p.get('id'))),
        tap(() => {
          this.loading = true;
          this.selectedDate = null;
          this.selectedScheduleId = null;
        }),
        switchMap(id => combineLatest([this.svc.getTourDetail(id), this.svc.getSchedules(id)])),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(([detail, schedules]) => {
        this.detail = detail;
        this.loading = false;
        this.applySchedules(schedules);
      });
  }

  /* ── Derived state ── */

  get selectedDateGroup(): DateGroup | undefined {
    return this.dateGroups.find(g => g.date === this.selectedDate);
  }

  get selectedSlot(): ActivitySchedule | undefined {
    return this.schedules.find(s => s.scheduleId === this.selectedScheduleId);
  }

  get remainingSeats(): number {
    const s = this.selectedSlot;
    return s ? Math.max(0, s.maxCapacity - s.bookedSeats) : 0;
  }

  get participantCount(): number {
    const n = Number(this.form.controls.participantCount.value);
    return Number.isFinite(n) ? n : 0;
  }

  get totalInr(): number {
    const slot = this.selectedSlot;
    return slot && this.form.controls.participantCount.valid ? slot.effectivePriceInr * this.participantCount : 0;
  }

  get isPriceSurged(): boolean {
    const slot = this.selectedSlot;
    return !!slot && !!this.detail && slot.effectivePriceInr > this.detail.activity.basePriceInr;
  }

  seatsLeft(s: ActivitySchedule): number {
    return Math.max(0, s.maxCapacity - s.bookedSeats);
  }

  isBookable(s: ActivitySchedule): boolean {
    return s.scheduleStatus === 'OPEN' && this.seatsLeft(s) > 0;
  }

  /* ── Actions ── */

  selectDate(date: string): void {
    this.selectedDate = date;
    const first = this.selectedDateGroup?.slots.find(s => this.isBookable(s));
    this.selectSlot(first ?? null);
  }

  selectSlot(slot: ActivitySchedule | null): void {
    if (slot && !this.isBookable(slot)) return;
    this.selectedScheduleId = slot?.scheduleId ?? null;
    this.errorMsg = '';
    const ctrl = this.form.controls.participantCount;
    if (slot && ctrl.value > this.seatsLeft(slot)) {
      ctrl.setValue(Math.max(1, this.seatsLeft(slot)));
    }
    ctrl.updateValueAndValidity();
  }

  stepParticipants(delta: number): void {
    const ctrl = this.form.controls.participantCount;
    const max = this.selectedSlot ? this.remainingSeats : 99;
    ctrl.setValue(Math.min(max, Math.max(1, this.participantCount + delta)));
    ctrl.markAsTouched();
  }

  submit(): void {
    const slot = this.selectedSlot;
    if (!this.auth.hasRole('TRAVELER')) {
      if (!this.auth.isLoggedIn()) {
        this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      }
      return;
    }
    if (!slot || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { participantCount, specialNotes, paymentMode } = this.form.getRawValue();
    this.submitting = true;
    this.errorMsg = '';

    this.svc
      .createBooking({ scheduleId: slot.scheduleId, participantCount: Number(participantCount), specialNotes, paymentMode })
      .pipe(finalize(() => (this.submitting = false)))
      .subscribe({
        next: booking => {
          this.confirmation = { booking, paymentMode, startTime: slot.startTime };
          this.copied = false;
          this.form.reset({ participantCount: 1, specialNotes: '', paymentMode });
        },
        error: err => (this.errorMsg = err?.error?.message ?? err?.message ?? 'Booking failed. Please try again.')
      });
  }

  copyRef(ref: string): void {
    navigator.clipboard?.writeText(ref).then(() => (this.copied = true)).catch(() => (this.copied = false));
  }

  @HostListener('document:keydown.escape')
  closeConfirmation(): void {
    this.confirmation = null;
  }

  /* ── Formatting ── */

  fmtDate(iso: string, withYear = false): string {
    return formatSlotDate(iso, withYear);
  }

  fmtTime(t: string): string {
    return formatSlotTime(t);
  }

  paymentLabel(mode: PaymentMode): string {
    return this.paymentModes.find(p => p.value === mode)?.label ?? mode;
  }

  mapsUrl(meetingPoint: string, city: string): string {
    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${meetingPoint}, ${city}`)}`;
  }

  trackSchedule(_: number, s: ActivitySchedule): number {
    return s.scheduleId;
  }

  /* ── Internals ── */

  private applySchedules(schedules: ActivitySchedule[]): void {
    this.schedules = schedules;
    const groups = new Map<string, ActivitySchedule[]>();
    schedules.forEach(s => groups.set(s.slotDate, [...(groups.get(s.slotDate) ?? []), s]));
    this.dateGroups = [...groups.entries()].map(([date, slots]) => ({
      date,
      slots,
      seatsLeft: slots.filter(s => s.scheduleStatus === 'OPEN').reduce((sum, s) => sum + this.seatsLeft(s), 0),
      minPrice: Math.min(...slots.map(s => s.effectivePriceInr))
    }));

    if (!this.selectedDate || !groups.has(this.selectedDate)) {
      const firstOpen = this.dateGroups.find(g => g.seatsLeft > 0);
      if (firstOpen) this.selectDate(firstOpen.date);
      return;
    }

    const current = this.selectedSlot;
    if (current && !this.isBookable(current)) {
      this.selectSlot(this.selectedDateGroup?.slots.find(s => this.isBookable(s)) ?? null);
    } else {
      this.form.controls.participantCount.updateValueAndValidity();
    }
  }
}
