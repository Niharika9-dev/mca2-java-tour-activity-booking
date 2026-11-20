import { Component, DestroyRef, HostListener, inject } from '@angular/core';
import { AsyncPipe, DatePipe, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { BehaviorSubject, combineLatest } from 'rxjs';
import { finalize, map } from 'rxjs/operators';
import { ApprovalStatus } from '../../core/models/booking.models';
import { ModerationItem, OperatorAdminService } from '../../core/services/operator-admin.service';
import { CATEGORY_META } from '../../core/services/tour-booking.service';
import { InrPipe } from '../../shared/pipes/inr.pipe';

type StatusTab = ApprovalStatus | 'ALL';

@Component({
  selector: 'app-admin-moderation',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, DatePipe, ReactiveFormsModule, InrPipe],
  templateUrl: './admin-moderation.component.html',
  styleUrls: ['./admin-moderation.component.css']
})
export class AdminModerationComponent {
  private readonly svc = inject(OperatorAdminService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly categoryMeta = CATEGORY_META;
  readonly tabs: { value: StatusTab; label: string }[] = [
    { value: 'PENDING', label: 'Pending review' },
    { value: 'APPROVED', label: 'Approved' },
    { value: 'REJECTED', label: 'Rejected' },
    { value: 'ALL', label: 'All listings' }
  ];

  readonly activeTab$ = new BehaviorSubject<StatusTab>('PENDING');
  readonly search$ = new BehaviorSubject<string>('');

  readonly vm$ = combineLatest([this.svc.getModerationQueue(), this.activeTab$, this.search$]).pipe(
    map(([items, tab, search]) => {
      const counts: Record<StatusTab, number> = {
        PENDING: items.filter(i => i.activity.approvalStatus === 'PENDING').length,
        APPROVED: items.filter(i => i.activity.approvalStatus === 'APPROVED').length,
        REJECTED: items.filter(i => i.activity.approvalStatus === 'REJECTED').length,
        ALL: items.length
      };
      const q = search.trim().toLowerCase();
      const list = items.filter(
        i =>
          (tab === 'ALL' || i.activity.approvalStatus === tab) &&
          (!q || [i.activity.title, i.activity.city, i.operator?.businessName ?? ''].some(t => t.toLowerCase().includes(q)))
      );
      return { counts, list, tab };
    })
  );

  readonly expanded = new Set<number>();
  busyId: number | null = null;
  rejectTarget: ModerationItem | null = null;
  actionError = '';
  toast = '';
  private toastTimer?: ReturnType<typeof setTimeout>;

  readonly rejectForm = this.fb.nonNullable.group({
    reason: ['', [Validators.required, Validators.minLength(15), Validators.maxLength(500)]]
  });

  readonly quickReasons = [
    'Description is too short — please add a detailed itinerary and inclusions.',
    'Meeting point is unclear — add a precise landmark and area.',
    'Pricing looks inconsistent with duration and inclusions.',
    'Safety information and licences for this adventure activity are missing.'
  ];

  constructor() {
    this.destroyRef.onDestroy(() => clearTimeout(this.toastTimer));
  }

  setTab(tab: StatusTab): void {
    this.activeTab$.next(tab);
  }

  onSearch(value: string): void {
    this.search$.next(value);
  }

  toggle(id: number): void {
    if (this.expanded.has(id)) {
      this.expanded.delete(id);
    } else {
      this.expanded.add(id);
    }
  }

  approve(item: ModerationItem): void {
    this.busyId = item.activity.activityId;
    this.actionError = '';
    this.svc
      .approveTour(item.activity.activityId)
      .pipe(finalize(() => (this.busyId = null)))
      .subscribe({
        next: a => this.showToast(`✓ “${a.title}” approved and now live in the catalog.`),
        error: err => this.showToast(this.msg(err))
      });
  }

  openReject(item: ModerationItem): void {
    this.rejectTarget = item;
    this.actionError = '';
    this.rejectForm.reset();
  }

  useQuickReason(reason: string): void {
    const ctrl = this.rejectForm.controls.reason;
    ctrl.setValue(ctrl.value ? `${ctrl.value.trim()} ${reason}` : reason);
    ctrl.markAsTouched();
  }

  @HostListener('document:keydown.escape')
  closeReject(): void {
    if (this.busyId === null) this.rejectTarget = null;
  }

  confirmReject(): void {
    const item = this.rejectTarget;
    if (!item || this.rejectForm.invalid) {
      this.rejectForm.markAllAsTouched();
      return;
    }
    this.busyId = item.activity.activityId;
    this.actionError = '';
    this.svc
      .rejectTour(item.activity.activityId, this.rejectForm.getRawValue().reason)
      .pipe(finalize(() => (this.busyId = null)))
      .subscribe({
        next: a => {
          this.rejectTarget = null;
          this.showToast(`“${a.title}” rejected — the operator has been notified.`);
        },
        error: err => (this.actionError = this.msg(err))
      });
  }

  trackItem(_: number, i: ModerationItem): number {
    return i.activity.activityId;
  }

  private showToast(message: string): void {
    this.toast = message;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => (this.toast = ''), 3500);
  }

  private msg(err: unknown): string {
    const e = err as { error?: { message?: string }; message?: string };
    return e?.error?.message ?? e?.message ?? 'Action failed. Please try again.';
  }
}
