import { Component, DestroyRef, HostListener, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { BehaviorSubject, of } from 'rxjs';
import { finalize, switchMap } from 'rxjs/operators';
import { Activity, ActivityCategory, ActivitySchedule } from '../../core/models/booking.models';
import { OperatorAdminService, OperatorTourRow } from '../../core/services/operator-admin.service';
import { CATEGORY_META } from '../../core/services/tour-booking.service';
import { formatSlotDate, formatSlotTime, isWeekend, isoDateOffset } from '../../core/utils/date.utils';
import { InrPipe } from '../../shared/pipes/inr.pipe';

type PricePreset = 'BASE' | 'WEEKEND' | 'FESTIVE' | 'CUSTOM';

const CITIES = ['Agra', 'Goa', 'Hampi', 'Jaipur', 'Leh', 'Manali', 'Munnar', 'Rishikesh', 'Udaipur', 'Varanasi'];
const PRESET_MULTIPLIER: Record<Exclude<PricePreset, 'CUSTOM'>, number> = { BASE: 1, WEEKEND: 1.15, FESTIVE: 1.3 };

@Component({
  selector: 'app-operator-dashboard',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, ReactiveFormsModule, RouterLink, InrPipe],
  templateUrl: './operator-dashboard.component.html',
  styleUrls: ['./operator-dashboard.component.css']
})
export class OperatorDashboardComponent {
  private readonly svc = inject(OperatorAdminService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly categoryMeta = CATEGORY_META;
  readonly categories = Object.keys(CATEGORY_META) as ActivityCategory[];
  readonly cities = CITIES;
  readonly minSlotDate = isoDateOffset(1);
  readonly presets: { value: PricePreset; label: string }[] = [
    { value: 'BASE', label: 'Base' },
    { value: 'WEEKEND', label: 'Weekend +15%' },
    { value: 'FESTIVE', label: 'Festive +30%' },
    { value: 'CUSTOM', label: 'Custom' }
  ];

  readonly kpis$ = this.svc.getKpis();
  readonly tours$ = this.svc.getMyTours();

  /* ── Toast ── */
  toast = '';
  private toastTimer?: ReturnType<typeof setTimeout>;

  /* ── Create / Edit tour modal ── */
  tourModal: { mode: 'create' | 'edit'; activity?: Activity } | null = null;
  savingTour = false;
  tourError = '';

  readonly tourForm = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(120)]],
    city: ['', Validators.required],
    category: this.fb.nonNullable.control<ActivityCategory>('ADVENTURE', Validators.required),
    durationHours: [3, [Validators.required, Validators.min(0.5), Validators.max(72)]],
    basePriceInr: [1500, [Validators.required, Validators.min(100), Validators.max(100000)]],
    meetingPoint: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(200)]],
    description: ['', [Validators.required, Validators.minLength(30), Validators.maxLength(1000)]]
  });

  /* ── Slots drawer ── */
  drawerTour: Activity | null = null;
  private readonly drawerTourId$ = new BehaviorSubject<number | null>(null);
  readonly drawerSlots$ = this.drawerTourId$.pipe(switchMap(id => (id ? this.svc.getTourSchedules(id) : of([]))));
  addingSlot = false;
  slotError = '';
  editingSlotId: number | null = null;
  editingSlot: ActivitySchedule | null = null;
  savingSlotEdit = false;

  readonly slotForm = this.fb.nonNullable.group({
    slotDate: [this.minSlotDate, Validators.required],
    startTime: ['09:00', Validators.required],
    maxCapacity: [12, [Validators.required, Validators.min(1), Validators.max(200)]],
    pricePreset: this.fb.nonNullable.control<PricePreset>('BASE'),
    effectivePriceInr: [0, [Validators.required, Validators.min(100), Validators.max(200000)]]
  });

  private readonly capacityAboveBooked: ValidatorFn = (c: AbstractControl): ValidationErrors | null =>
    this.editingSlot && Number(c.value) < this.editingSlot.bookedSeats ? { belowBooked: { booked: this.editingSlot.bookedSeats } } : null;

  readonly slotEditForm = this.fb.nonNullable.group({
    maxCapacity: [1, [Validators.required, Validators.min(1), Validators.max(200), this.capacityAboveBooked]],
    effectivePriceInr: [0, [Validators.required, Validators.min(100), Validators.max(200000)]]
  });

  constructor() {
    this.slotForm.controls.pricePreset.valueChanges.subscribe(() => this.applyPreset());
    this.destroyRef.onDestroy(() => clearTimeout(this.toastTimer));
  }

  /* ══════════════ Tour modal ══════════════ */

  openCreate(): void {
    this.tourForm.reset();
    this.tourError = '';
    this.tourModal = { mode: 'create' };
  }

  openEdit(activity: Activity): void {
    this.tourForm.reset({
      title: activity.title,
      city: activity.city,
      category: activity.category,
      durationHours: activity.durationHours,
      basePriceInr: activity.basePriceInr,
      meetingPoint: activity.meetingPoint,
      description: activity.description
    });
    this.tourError = '';
    this.tourModal = { mode: 'edit', activity };
  }

  closeTourModal(): void {
    if (!this.savingTour) this.tourModal = null;
  }

  saveTour(): void {
    if (!this.tourModal || this.tourForm.invalid) {
      this.tourForm.markAllAsTouched();
      return;
    }
    const payload = this.tourForm.getRawValue();
    const editing = this.tourModal.activity;
    const req$ = editing ? this.svc.updateTour(editing.activityId, payload) : this.svc.createTour(payload);

    this.savingTour = true;
    this.tourError = '';
    req$.pipe(finalize(() => (this.savingTour = false))).subscribe({
      next: a => {
        this.tourModal = null;
        if (this.drawerTour?.activityId === a.activityId) this.drawerTour = a;
        this.showToast(
          editing
            ? editing.approvalStatus === 'REJECTED'
              ? `“${a.title}” updated and re-submitted for review.`
              : `“${a.title}” updated.`
            : `“${a.title}” submitted for admin approval.`
        );
      },
      error: err => (this.tourError = this.msg(err))
    });
  }

  fieldInvalid(name: keyof OperatorDashboardComponent['tourForm']['controls']): boolean {
    const c = this.tourForm.controls[name];
    return c.invalid && c.touched;
  }

  /* ══════════════ Slots drawer ══════════════ */

  openSlots(activity: Activity): void {
    this.drawerTour = activity;
    this.drawerTourId$.next(activity.activityId);
    this.slotError = '';
    this.cancelSlotEdit();
    this.slotForm.reset({
      slotDate: this.minSlotDate,
      startTime: '09:00',
      maxCapacity: 12,
      pricePreset: isWeekend(this.minSlotDate) ? 'WEEKEND' : 'BASE',
      effectivePriceInr: activity.basePriceInr
    });
    this.applyPreset();
  }

  closeSlots(): void {
    this.drawerTour = null;
    this.drawerTourId$.next(null);
  }

  onSlotDateChange(): void {
    const preset = this.slotForm.controls.pricePreset.value;
    if (preset === 'BASE' || preset === 'WEEKEND') {
      this.slotForm.controls.pricePreset.setValue(isWeekend(this.slotForm.controls.slotDate.value) ? 'WEEKEND' : 'BASE');
    }
  }

  get slotDateIsWeekend(): boolean {
    const d = this.slotForm.controls.slotDate.value;
    return !!d && isWeekend(d);
  }

  get priceDeltaPct(): number {
    const base = this.drawerTour?.basePriceInr ?? 0;
    const price = Number(this.slotForm.controls.effectivePriceInr.value);
    return base ? Math.round(((price - base) / base) * 100) : 0;
  }

  onCustomPrice(): void {
    if (this.slotForm.controls.pricePreset.value !== 'CUSTOM') {
      this.slotForm.controls.pricePreset.setValue('CUSTOM', { emitEvent: false });
    }
  }

  addSlot(): void {
    if (!this.drawerTour || this.slotForm.invalid) {
      this.slotForm.markAllAsTouched();
      return;
    }
    const { slotDate, startTime, maxCapacity, effectivePriceInr } = this.slotForm.getRawValue();
    this.addingSlot = true;
    this.slotError = '';
    this.svc
      .addSchedule(this.drawerTour.activityId, { slotDate, startTime, maxCapacity: Number(maxCapacity), effectivePriceInr: Number(effectivePriceInr) })
      .pipe(finalize(() => (this.addingSlot = false)))
      .subscribe({
        next: s => this.showToast(`Slot added: ${this.fmtDate(s.slotDate)}, ${this.fmtTime(s.startTime)}.`),
        error: err => (this.slotError = this.msg(err))
      });
  }

  startSlotEdit(s: ActivitySchedule): void {
    this.editingSlotId = s.scheduleId;
    this.editingSlot = s;
    this.slotError = '';
    this.slotEditForm.reset({ maxCapacity: s.maxCapacity, effectivePriceInr: s.effectivePriceInr });
  }

  cancelSlotEdit(): void {
    this.editingSlotId = null;
    this.editingSlot = null;
  }

  saveSlotEdit(): void {
    if (!this.editingSlotId || this.slotEditForm.invalid) {
      this.slotEditForm.markAllAsTouched();
      return;
    }
    const { maxCapacity, effectivePriceInr } = this.slotEditForm.getRawValue();
    this.savingSlotEdit = true;
    this.svc
      .updateSchedule(this.editingSlotId, { maxCapacity: Number(maxCapacity), effectivePriceInr: Number(effectivePriceInr) })
      .pipe(finalize(() => (this.savingSlotEdit = false)))
      .subscribe({
        next: () => {
          this.cancelSlotEdit();
          this.showToast('Slot updated.');
        },
        error: err => (this.slotError = this.msg(err))
      });
  }

  isEditable(s: ActivitySchedule): boolean {
    return s.scheduleStatus !== 'CANCELLED' && s.scheduleStatus !== 'COMPLETED';
  }

  occupancyPct(s: ActivitySchedule): number {
    return s.maxCapacity ? Math.round((s.bookedSeats / s.maxCapacity) * 100) : 0;
  }

  /* ══════════════ Misc ══════════════ */

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.tourModal) this.closeTourModal();
    else if (this.drawerTour) this.closeSlots();
  }

  fmtDate(iso: string): string {
    return formatSlotDate(iso);
  }

  fmtTime(t: string): string {
    return formatSlotTime(t);
  }

  trackTour(_: number, r: OperatorTourRow): number {
    return r.activity.activityId;
  }

  trackSlot(_: number, s: ActivitySchedule): number {
    return s.scheduleId;
  }

  private applyPreset(): void {
    const preset = this.slotForm.controls.pricePreset.value;
    const base = this.drawerTour?.basePriceInr;
    if (!base || preset === 'CUSTOM') return;
    this.slotForm.controls.effectivePriceInr.setValue(Math.round((base * PRESET_MULTIPLIER[preset]) / 10) * 10);
  }

  private showToast(message: string): void {
    this.toast = message;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => (this.toast = ''), 3500);
  }

  private msg(err: unknown): string {
    const e = err as { error?: { message?: string }; message?: string };
    return e?.error?.message ?? e?.message ?? 'Something went wrong. Please try again.';
  }
}
