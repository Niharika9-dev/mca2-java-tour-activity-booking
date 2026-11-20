import { Component, DestroyRef, HostListener, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { RouterLink } from '@angular/router';
import { map } from 'rxjs/operators';
import { BookingStatus } from '../../core/models/booking.models';
import { BookingView, CATEGORY_META, TourBookingService } from '../../core/services/tour-booking.service';
import { formatSlotDate, formatSlotTime, parseIsoDate, todayIso } from '../../core/utils/date.utils';
import { InrPipe } from '../../shared/pipes/inr.pipe';
import { BookingChatComponent } from '../../shared/booking-chat/booking-chat.component';

type Tab = 'upcoming' | 'past';

const ACTIVE_STATUSES: BookingStatus[] = ['CONFIRMED', 'PENDING'];

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, RouterLink, InrPipe, BookingChatComponent],
  templateUrl: './my-bookings.component.html',
  styleUrls: ['./my-bookings.component.css']
})
export class MyBookingsComponent {
  private readonly svc = inject(TourBookingService);
  private readonly destroyRef = inject(DestroyRef);

  readonly categoryMeta = CATEGORY_META;
  tab: Tab = 'upcoming';
  readonly openChats = new Set<number>();

  toCancel: BookingView | null = null;
  cancelling = false;
  cancelError = '';
  toast = '';
  private toastTimer?: ReturnType<typeof setTimeout>;

  readonly vm$ = this.svc.getMyBookings().pipe(
    map(list => {
      const upcoming = list
        .filter(b => this.isUpcoming(b))
        .sort((a, b) => (a.slotDate + a.startTime).localeCompare(b.slotDate + b.startTime));
      const past = list
        .filter(b => !this.isUpcoming(b))
        .sort((a, b) => (b.slotDate + b.startTime).localeCompare(a.slotDate + a.startTime));
      return { upcoming, past };
    })
  );

  constructor() {
    this.destroyRef.onDestroy(() => clearTimeout(this.toastTimer));
  }

  isUpcoming(b: BookingView): boolean {
    return ACTIVE_STATUSES.includes(b.bookingStatus) && b.slotDate >= todayIso();
  }

  canCancel(b: BookingView): boolean {
    return this.isUpcoming(b);
  }

  toggleChat(bookingId: number): void {
    if (this.openChats.has(bookingId)) {
      this.openChats.delete(bookingId);
    } else {
      this.openChats.add(bookingId);
    }
  }

  askCancel(b: BookingView): void {
    this.cancelError = '';
    this.toCancel = b;
  }

  @HostListener('document:keydown.escape')
  dismissCancel(): void {
    if (!this.cancelling) this.toCancel = null;
  }

  confirmCancel(): void {
    const b = this.toCancel;
    if (!b) return;
    this.cancelling = true;
    this.cancelError = '';
    this.svc.cancelBooking(b.bookingId).subscribe({
      next: () => {
        this.cancelling = false;
        this.toCancel = null;
        this.openChats.delete(b.bookingId);
        this.showToast(`Booking ${b.bookingRef} cancelled — ${b.participantCount} seat(s) released.`);
      },
      error: err => {
        this.cancelling = false;
        this.cancelError = err?.error?.message ?? err?.message ?? 'Could not cancel this booking.';
      }
    });
  }

  daysUntil(iso: string): number {
    const ms = parseIsoDate(iso).getTime() - parseIsoDate(todayIso()).getTime();
    return Math.round(ms / 86_400_000);
  }

  dayNum(iso: string): string {
    return String(parseIsoDate(iso).getDate());
  }

  monthShort(iso: string): string {
    return parseIsoDate(iso).toLocaleDateString('en-IN', { month: 'short' });
  }

  fmtDate(iso: string): string {
    return formatSlotDate(iso, true);
  }

  fmtTime(t: string): string {
    return t ? formatSlotTime(t) : '';
  }

  trackById(_: number, b: BookingView): number {
    return b.bookingId;
  }

  private showToast(message: string): void {
    this.toast = message;
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => (this.toast = ''), 4000);
  }
}
