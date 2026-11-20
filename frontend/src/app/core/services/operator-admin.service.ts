import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, switchMap, tap } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { Activity, ActivitySchedule, CoordinationMessage } from '../models/booking.models';
import {
  ActivityUpsertRequest,
  ModerationItem,
  OperatorKpis,
  OperatorTourRow,
  ScheduleCreateRequest,
  ScheduleStatusRequest,
  ScheduleUpdateRequest,
  SlotManifest
} from '../models/operator-admin.models';
import { DataRefreshService } from './data-refresh.service';

/* DTOs live in core/models; re-exported so existing component imports keep working. */
export * from '../models/operator-admin.models';

const API = environment.apiUrl;
const MANIFEST_POLL_MS = 15_000;

/**
 * Operator workspace + admin moderation API client (Spring Boot /api/v1/operator, /api/v1/admin).
 * The offline in-memory twin is MockOperatorAdminService (environment.useMockApi = true).
 */
@Injectable({ providedIn: 'root' })
export class OperatorAdminService {
  private readonly http = inject(HttpClient);
  private readonly refresh = inject(DataRefreshService);

  /* ══════════════ Operator: tours ══════════════ */

  /** GET /operator/activities */
  getMyTours(): Observable<OperatorTourRow[]> {
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<OperatorTourRow[]>(`${API}/operator/activities`)
        .pipe(catchError(() => of([] as OperatorTourRow[]))))
    );
  }

  /** GET /operator/dashboard/kpis */
  getKpis(): Observable<OperatorKpis> {
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<OperatorKpis>(`${API}/operator/dashboard/kpis`).pipe(
        catchError(() => of<OperatorKpis>({ activeTours: 0, pendingTours: 0, upcomingSlots: 0, confirmedTravelers: 0, revenueInr: 0 }))
      ))
    );
  }

  /** POST /operator/activities — new tours start PENDING. */
  createTour(req: ActivityUpsertRequest): Observable<Activity> {
    return this.http.post<Activity>(`${API}/operator/activities`, req).pipe(tap(() => this.refresh.notify()));
  }

  /** PUT /operator/activities/{id} — a REJECTED tour is re-submitted as PENDING. */
  updateTour(activityId: number, req: ActivityUpsertRequest): Observable<Activity> {
    return this.http.put<Activity>(`${API}/operator/activities/${activityId}`, req).pipe(tap(() => this.refresh.notify()));
  }

  /* ══════════════ Operator: slots & pricing ══════════════ */

  /** GET /operator/activities/{id}/schedules — all slots from today. */
  getTourSchedules(activityId: number): Observable<ActivitySchedule[]> {
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<ActivitySchedule[]>(`${API}/operator/activities/${activityId}/schedules`)
        .pipe(catchError(() => of([] as ActivitySchedule[]))))
    );
  }

  /** POST /operator/activities/{id}/schedules */
  addSchedule(activityId: number, req: ScheduleCreateRequest): Observable<ActivitySchedule> {
    return this.http.post<ActivitySchedule>(`${API}/operator/activities/${activityId}/schedules`, req)
      .pipe(tap(() => this.refresh.notify()));
  }

  /** PATCH /operator/schedules/{id} — capacity / dynamic price. */
  updateSchedule(scheduleId: number, req: ScheduleUpdateRequest): Observable<ActivitySchedule> {
    return this.http.patch<ActivitySchedule>(`${API}/operator/schedules/${scheduleId}`, req)
      .pipe(tap(() => this.refresh.notify()));
  }

  /* ══════════════ Operator: manifest & trip status ══════════════ */

  /** GET /operator/schedules/{id}/manifest — polled so new traveler messages show up. */
  getManifest(scheduleId: number): Observable<SlotManifest | null> {
    return this.refresh.changesOrEvery(MANIFEST_POLL_MS).pipe(
      switchMap(() => this.http.get<SlotManifest>(`${API}/operator/schedules/${scheduleId}/manifest`)
        .pipe(catchError(() => of(null))))
    );
  }

  /** PATCH /operator/schedules/{id}/status — RESCHEDULED / CANCELLED / COMPLETED cascades run server-side. */
  updateScheduleStatus(scheduleId: number, req: ScheduleStatusRequest): Observable<ActivitySchedule> {
    return this.http.patch<ActivitySchedule>(`${API}/operator/schedules/${scheduleId}/status`, req)
      .pipe(tap(() => this.refresh.notify()));
  }

  /** POST /bookings/{id}/messages */
  sendTravelerReply(bookingId: number, messageText: string): Observable<CoordinationMessage> {
    return this.http.post<CoordinationMessage>(`${API}/bookings/${bookingId}/messages`, { messageText: messageText.trim() })
      .pipe(tap(() => this.refresh.notify()));
  }

  /* ══════════════ Admin: moderation ══════════════ */

  /** GET /admin/activities?status=ALL */
  getModerationQueue(): Observable<ModerationItem[]> {
    const params = new HttpParams().set('status', 'ALL');
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<ModerationItem[]>(`${API}/admin/activities`, { params })
        .pipe(catchError(() => of([] as ModerationItem[]))))
    );
  }

  /** PATCH /admin/activities/{id}/approve — requires a verified operator. */
  approveTour(activityId: number): Observable<Activity> {
    return this.http.patch<Activity>(`${API}/admin/activities/${activityId}/approve`, {})
      .pipe(tap(() => this.refresh.notify()));
  }

  /** PATCH /admin/activities/{id}/reject */
  rejectTour(activityId: number, reason: string): Observable<Activity> {
    return this.http.patch<Activity>(`${API}/admin/activities/${activityId}/reject`, { reason: reason.trim() })
      .pipe(tap(() => this.refresh.notify()));
  }
}
