import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, combineLatest, timer } from 'rxjs';
import { delay, map } from 'rxjs/operators';
import {
  Activity,
  ActivityCategory,
  ActivitySchedule,
  ApiError,
  ApprovalStatus,
  Booking,
  CoordinationMessage,
  ScheduleStatus
} from '../models/booking.models';
import { AuthService } from './auth.service';
import { OPERATORS, TRAVELER_DIRECTORY, MockTourBookingService } from './tour-booking.mock.service';
import { OperatorProfile } from '../models/tour-view.models';
import {
  ActivityUpsertRequest, ManifestRow, ModerationItem, ModerationNote, OperatorKpis, OperatorTourRow,
  ScheduleCreateRequest, ScheduleStatusRequest, ScheduleUpdateRequest, SlotManifest
} from '../models/operator-admin.models';
import type { OperatorAdminService } from './operator-admin.service';
import { todayIso } from '../utils/date.utils';

const LATENCY_MS = 250;
const ACTIVE_BOOKING = (b: Booking) => b.bookingStatus === 'CONFIRMED' || b.bookingStatus === 'PENDING';
const TERMINAL_SCHEDULE: ScheduleStatus[] = ['COMPLETED', 'CANCELLED'];

/* ───────────────────────── Service ───────────────────────── */

@Injectable()
export class MockOperatorAdminService implements Pick<OperatorAdminService, keyof OperatorAdminService> {
  /** Kept for the real backend — see the `// HTTP:` comments on each method. */
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  /** MOCK ONLY: shares the in-memory tables with the traveler screens. */
  private readonly db = inject(MockTourBookingService).store;

  private readonly notes$ = new BehaviorSubject<ModerationNote[]>([
    { activityId: 1016, decision: 'REJECTED', reason: 'Description and itinerary are too thin. Please add the route, safety arrangements for night-time ghats and what is included.', decidedAt: new Date(Date.now() - 2 * 86_400_000).toISOString() }
  ]);

  private get operatorId(): number {
    return this.auth.currentUser?.userId ?? -1;
  }

  /* ══════════════ Operator: tours ══════════════ */

  getMyTours(): Observable<OperatorTourRow[]> {
    // HTTP: return this.http.get<OperatorTourRow[]>('/api/v1/operator/activities');
    const today = todayIso();
    return combineLatest([this.db.activities$, this.db.schedules$, this.notes$, this.auth.currentUser$]).pipe(
      map(([activities, schedules, notes, user]) =>
        activities
          .filter(a => a.operatorId === user?.userId)
          .map(activity => {
            const upcoming = schedules.filter(
              s => s.activityId === activity.activityId && s.slotDate > today && !TERMINAL_SCHEDULE.includes(s.scheduleStatus)
            );
            return {
              activity,
              upcomingSlots: upcoming.length,
              seatsSold: upcoming.reduce((sum, s) => sum + s.bookedSeats, 0),
              moderationNote: notes.find(n => n.activityId === activity.activityId) ?? null
            };
          })
          .sort((a, b) => b.activity.activityId - a.activity.activityId)
      ),
      delay(LATENCY_MS)
    );
  }

  getKpis(): Observable<OperatorKpis> {
    // HTTP: return this.http.get<OperatorKpis>('/api/v1/operator/dashboard/kpis');
    const today = todayIso();
    return combineLatest([this.db.activities$, this.db.schedules$, this.db.bookings$, this.auth.currentUser$]).pipe(
      map(([activities, schedules, bookings, user]) => {
        const mine = activities.filter(a => a.operatorId === user?.userId);
        const mineIds = new Set(mine.map(a => a.activityId));
        const mySchedules = schedules.filter(s => mineIds.has(s.activityId));
        const myScheduleIds = new Set(mySchedules.map(s => s.scheduleId));
        const upcomingIds = new Set(
          mySchedules.filter(s => s.slotDate > today && !TERMINAL_SCHEDULE.includes(s.scheduleStatus)).map(s => s.scheduleId)
        );
        const myBookings = bookings.filter(b => myScheduleIds.has(b.scheduleId));
        return {
          activeTours: mine.filter(a => a.approvalStatus === 'APPROVED').length,
          pendingTours: mine.filter(a => a.approvalStatus === 'PENDING').length,
          upcomingSlots: upcomingIds.size,
          confirmedTravelers: myBookings
            .filter(b => b.bookingStatus === 'CONFIRMED' && upcomingIds.has(b.scheduleId))
            .reduce((sum, b) => sum + b.participantCount, 0),
          revenueInr: myBookings
            .filter(b => b.bookingStatus === 'CONFIRMED' || b.bookingStatus === 'COMPLETED')
            .reduce((sum, b) => sum + b.totalAmountInr, 0)
        };
      })
    );
  }

  createTour(req: ActivityUpsertRequest): Observable<Activity> {
    // HTTP: return this.http.post<Activity>('/api/v1/operator/activities', req);
    return timer(LATENCY_MS).pipe(
      map(() => {
        this.requireRole('OPERATOR');
        const activity: Activity = {
          ...this.clean(req),
          activityId: this.nextId(this.db.activities$.value.map(a => a.activityId)),
          operatorId: this.operatorId,
          approvalStatus: 'PENDING'
        };
        this.db.activities$.next([...this.db.activities$.value, activity]);
        return activity;
      })
    );
  }

  updateTour(activityId: number, req: ActivityUpsertRequest): Observable<Activity> {
    // HTTP: return this.http.put<Activity>(`/api/v1/operator/activities/${activityId}`, req);
    return timer(LATENCY_MS).pipe(
      map(() => {
        const current = this.ownActivity(activityId);
        const updated: Activity = {
          ...current,
          ...this.clean(req),
          // A rejected listing is re-submitted for moderation once edited.
          approvalStatus: current.approvalStatus === 'REJECTED' ? 'PENDING' : current.approvalStatus
        };
        this.db.activities$.next(this.db.activities$.value.map(a => (a.activityId === activityId ? updated : a)));
        return updated;
      })
    );
  }

  /* ══════════════ Operator: slots & pricing ══════════════ */

  getTourSchedules(activityId: number): Observable<ActivitySchedule[]> {
    // HTTP: return this.http.get<ActivitySchedule[]>(`/api/v1/operator/activities/${activityId}/schedules`, { params: { from: todayIso() } });
    const today = todayIso();
    return this.db.schedules$.pipe(
      map(list =>
        list
          .filter(s => s.activityId === activityId && s.slotDate >= today)
          .sort((a, b) => (a.slotDate + a.startTime).localeCompare(b.slotDate + b.startTime))
      )
    );
  }

  addSchedule(activityId: number, req: ScheduleCreateRequest): Observable<ActivitySchedule> {
    // HTTP: return this.http.post<ActivitySchedule>(`/api/v1/operator/activities/${activityId}/schedules`, req);
    return timer(LATENCY_MS).pipe(
      map(() => {
        const activity = this.ownActivity(activityId);
        if (activity.approvalStatus !== 'APPROVED') {
          throw this.error(409, 'Slots can only be added once the tour is approved.');
        }
        if (req.slotDate <= todayIso()) {
          throw this.error(400, 'Slot date must be in the future.');
        }
        const clash = this.db.schedules$.value.some(
          s => s.activityId === activityId && s.slotDate === req.slotDate && s.startTime === req.startTime && s.scheduleStatus !== 'CANCELLED'
        );
        if (clash) {
          throw this.error(409, 'A slot already exists for this date and time.');
        }
        const schedule: ActivitySchedule = {
          scheduleId: this.nextId(this.db.schedules$.value.map(s => s.scheduleId)),
          activityId,
          slotDate: req.slotDate,
          startTime: req.startTime,
          maxCapacity: req.maxCapacity,
          bookedSeats: 0,
          effectivePriceInr: Math.round(req.effectivePriceInr),
          scheduleStatus: 'OPEN'
        };
        this.db.schedules$.next([...this.db.schedules$.value, schedule]);
        return schedule;
      })
    );
  }

  updateSchedule(scheduleId: number, req: ScheduleUpdateRequest): Observable<ActivitySchedule> {
    // HTTP: return this.http.patch<ActivitySchedule>(`/api/v1/operator/schedules/${scheduleId}`, req);
    return timer(LATENCY_MS).pipe(
      map(() => {
        const s = this.ownSchedule(scheduleId);
        if (TERMINAL_SCHEDULE.includes(s.scheduleStatus)) {
          throw this.error(409, `A ${s.scheduleStatus.toLowerCase()} slot cannot be edited.`);
        }
        if (req.maxCapacity < s.bookedSeats) {
          throw this.error(400, `Capacity cannot be lower than the ${s.bookedSeats} seats already booked.`);
        }
        const scheduleStatus: ScheduleStatus =
          s.scheduleStatus === 'OPEN' || s.scheduleStatus === 'FULL'
            ? s.bookedSeats >= req.maxCapacity ? 'FULL' : 'OPEN'
            : s.scheduleStatus;
        const updated = { ...s, maxCapacity: req.maxCapacity, effectivePriceInr: Math.round(req.effectivePriceInr), scheduleStatus };
        this.replaceSchedule(updated);
        return updated;
      })
    );
  }

  /* ══════════════ Operator: manifest & trip status ══════════════ */

  getManifest(scheduleId: number): Observable<SlotManifest | null> {
    // HTTP: return this.http.get<SlotManifest>(`/api/v1/operator/schedules/${scheduleId}/manifest`);
    return combineLatest([this.db.schedules$, this.db.activities$, this.db.bookings$, this.db.messages$, this.auth.currentUser$]).pipe(
      map(([schedules, activities, bookings, messages, user]) => {
        const schedule = schedules.find(s => s.scheduleId === scheduleId);
        const activity = activities.find(a => a.activityId === schedule?.activityId);
        if (!schedule || !activity || activity.operatorId !== user?.userId) return null;

        const all = bookings.filter(b => b.scheduleId === scheduleId);
        const listed = all.filter(b => b.bookingStatus !== 'CANCELLED');
        const rows: ManifestRow[] = listed
          .map(booking => {
            const t = TRAVELER_DIRECTORY.find(x => x.userId === booking.travelerId);
            const thread = messages.filter(m => m.bookingId === booking.bookingId).sort((a, b) => a.sentAt.localeCompare(b.sentAt));
            return {
              booking,
              travelerName: t?.fullName ?? `Traveler #${booking.travelerId}`,
              travelerPhone: t?.phone ?? '—',
              messageCount: thread.length,
              lastMessageFromTraveler: thread.length > 0 && thread[thread.length - 1].senderRole === 'TRAVELER'
            };
          })
          .sort((a, b) => a.travelerName.localeCompare(b.travelerName));

        return {
          schedule,
          activity,
          rows,
          cancelledCount: all.length - listed.length,
          headcount: listed.reduce((sum, r) => sum + r.participantCount, 0),
          collectedInr: listed.filter(b => b.bookingStatus !== 'PENDING').reduce((sum, b) => sum + b.totalAmountInr, 0)
        };
      })
    );
  }

  updateScheduleStatus(scheduleId: number, req: ScheduleStatusRequest): Observable<ActivitySchedule> {
    // HTTP: return this.http.patch<ActivitySchedule>(`/api/v1/operator/schedules/${scheduleId}/status`, req);
    return timer(LATENCY_MS * 2).pipe(
      map(() => {
        const s = this.ownSchedule(scheduleId);
        if (TERMINAL_SCHEDULE.includes(s.scheduleStatus)) {
          throw this.error(409, `This trip is already ${s.scheduleStatus.toLowerCase()}.`);
        }
        if (req.scheduleStatus === 'OPEN' && s.bookedSeats >= s.maxCapacity) {
          throw this.error(409, 'All seats are booked — increase capacity before reopening.');
        }

        let updated: ActivitySchedule = { ...s, scheduleStatus: req.scheduleStatus };
        let bookingStatusChange: ((b: Booking) => Booking) | null = null;
        let autoNote = '';

        switch (req.scheduleStatus) {
          case 'RESCHEDULED': {
            if (!req.newSlotDate || !req.newStartTime) {
              throw this.error(400, 'New date and time are required to reschedule.');
            }
            if (req.newSlotDate <= todayIso()) {
              throw this.error(400, 'The new date must be in the future.');
            }
            updated = { ...updated, slotDate: req.newSlotDate, startTime: req.newStartTime };
            bookingStatusChange = b => ({ ...b, slotDate: req.newSlotDate! });
            autoNote = `Your trip has been rescheduled to ${req.newSlotDate} at ${req.newStartTime}.`;
            break;
          }
          case 'CANCELLED':
            bookingStatusChange = b => ({ ...b, bookingStatus: 'CANCELLED' });
            autoNote = 'Unfortunately this trip has been cancelled by the operator. A full refund will be initiated.';
            break;
          case 'COMPLETED':
            bookingStatusChange = b => (b.bookingStatus === 'CONFIRMED' ? { ...b, bookingStatus: 'COMPLETED' } : b);
            break;
        }

        this.replaceSchedule(updated);

        const affected = this.db.bookings$.value.filter(b => b.scheduleId === scheduleId && ACTIVE_BOOKING(b));
        if (bookingStatusChange) {
          const ids = new Set(affected.map(b => b.bookingId));
          this.db.bookings$.next(this.db.bookings$.value.map(b => (ids.has(b.bookingId) ? bookingStatusChange!(b) : b)));
        }

        const broadcast = [autoNote, req.noteToTravelers?.trim()].filter(Boolean).join('\n\n');
        if (broadcast && affected.length) {
          this.broadcast(affected.map(b => b.bookingId), broadcast);
        }
        return updated;
      })
    );
  }

  sendTravelerReply(bookingId: number, messageText: string): Observable<CoordinationMessage> {
    // HTTP: return this.http.post<CoordinationMessage>(`/api/v1/bookings/${bookingId}/messages`, { messageText });
    return timer(150).pipe(
      map(() => {
        this.requireRole('OPERATOR');
        const msg = this.buildOperatorMessage(bookingId, messageText.trim(), 0);
        this.db.messages$.next([...this.db.messages$.value, msg]);
        return msg;
      })
    );
  }

  /* ══════════════ Admin: moderation ══════════════ */

  getModerationQueue(): Observable<ModerationItem[]> {
    // HTTP: return this.http.get<ModerationItem[]>('/api/v1/admin/activities', { params: { status: 'ALL' } });
    return combineLatest([this.db.activities$, this.notes$]).pipe(
      map(([activities, notes]) =>
        activities
          .map(activity => ({
            activity,
            operator: OPERATORS.find(o => o.operatorId === activity.operatorId) ?? null,
            note: notes.find(n => n.activityId === activity.activityId) ?? null
          }))
          .sort((a, b) => b.activity.activityId - a.activity.activityId)
      ),
      delay(LATENCY_MS)
    );
  }

  approveTour(activityId: number): Observable<Activity> {
    // HTTP: return this.http.patch<Activity>(`/api/v1/admin/activities/${activityId}/approve`, {});
    return this.moderate(activityId, 'APPROVED', null);
  }

  rejectTour(activityId: number, reason: string): Observable<Activity> {
    // HTTP: return this.http.patch<Activity>(`/api/v1/admin/activities/${activityId}/reject`, { reason });
    return this.moderate(activityId, 'REJECTED', reason.trim());
  }

  /* ───────────────────────── Mock internals ───────────────────────── */

  private moderate(activityId: number, decision: ApprovalStatus, reason: string | null): Observable<Activity> {
    return timer(LATENCY_MS * 2).pipe(
      map(() => {
        this.requireRole('ADMIN');
        const current = this.db.activities$.value.find(a => a.activityId === activityId);
        if (!current) throw this.error(404, 'Listing not found.');
        if (current.approvalStatus === decision) throw this.error(409, `Listing is already ${decision.toLowerCase()}.`);
        const updated: Activity = { ...current, approvalStatus: decision };
        this.db.activities$.next(this.db.activities$.value.map(a => (a.activityId === activityId ? updated : a)));
        this.notes$.next([
          ...this.notes$.value.filter(n => n.activityId !== activityId),
          { activityId, decision, reason, decidedAt: new Date().toISOString() }
        ]);
        return updated;
      })
    );
  }

  private broadcast(bookingIds: number[], text: string): void {
    const msgs = bookingIds.map((id, i) => this.buildOperatorMessage(id, text, i));
    this.db.messages$.next([...this.db.messages$.value, ...msgs]);
  }

  private buildOperatorMessage(bookingId: number, messageText: string, offset: number): CoordinationMessage {
    const operator = OPERATORS.find(o => o.operatorId === this.operatorId);
    return {
      messageId: this.nextId(this.db.messages$.value.map(m => m.messageId)) + offset,
      bookingId,
      senderName: operator?.businessName ?? this.auth.currentUser?.fullName ?? 'Tour Operator',
      senderRole: 'OPERATOR',
      messageText,
      sentAt: new Date().toISOString()
    };
  }

  private ownActivity(activityId: number): Activity {
    this.requireRole('OPERATOR');
    const a = this.db.activities$.value.find(x => x.activityId === activityId);
    if (!a) throw this.error(404, 'Tour not found.');
    if (a.operatorId !== this.operatorId) throw this.error(403, 'You can only manage your own tours.');
    return a;
  }

  private ownSchedule(scheduleId: number): ActivitySchedule {
    const s = this.db.schedules$.value.find(x => x.scheduleId === scheduleId);
    if (!s) throw this.error(404, 'Slot not found.');
    this.ownActivity(s.activityId);
    return s;
  }

  private replaceSchedule(updated: ActivitySchedule): void {
    this.db.schedules$.next(this.db.schedules$.value.map(s => (s.scheduleId === updated.scheduleId ? updated : s)));
  }

  private requireRole(role: 'OPERATOR' | 'ADMIN'): void {
    if (!this.auth.hasRole(role)) throw this.error(403, `Only ${role.toLowerCase()}s can perform this action.`);
  }

  private clean(req: ActivityUpsertRequest): ActivityUpsertRequest {
    return {
      title: req.title.trim(),
      city: req.city.trim(),
      category: req.category,
      durationHours: Number(req.durationHours),
      basePriceInr: Math.round(Number(req.basePriceInr)),
      meetingPoint: req.meetingPoint.trim(),
      description: req.description.trim()
    };
  }

  private nextId(ids: number[]): number {
    return (ids.length ? Math.max(...ids) : 0) + 1;
  }

  private error(status: number, message: string): ApiError {
    return { status, message, timestamp: new Date().toISOString() };
  }
}
