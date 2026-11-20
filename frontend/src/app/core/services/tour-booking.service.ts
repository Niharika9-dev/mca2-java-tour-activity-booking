import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, distinctUntilChanged, filter, switchMap, tap } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { Activity, ActivitySchedule, Booking, CoordinationMessage } from '../models/booking.models';
import { BookingView, CheckoutRequest, TourDetail } from '../models/tour-view.models';
import { DataRefreshService } from './data-refresh.service';

/* View models live in core/models; re-exported so existing component imports keep working. */
export * from '../models/tour-view.models';

const API = environment.apiUrl;
const MESSAGE_POLL_MS = 10_000;

/**
 * Traveler-facing API client (Spring Boot /api/v1).
 * The offline in-memory twin is MockTourBookingService (environment.useMockApi = true).
 */
@Injectable({ providedIn: 'root' })
export class TourBookingService {
  private readonly http = inject(HttpClient);
  private readonly refresh = inject(DataRefreshService);

  /* ── Catalog ── */

  /** GET /activities — approved tours (filtering is done client-side by the catalog form). */
  getApprovedActivities(): Observable<Activity[]> {
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<Activity[]>(`${API}/activities`).pipe(catchError(() => of([] as Activity[]))))
    );
  }

  /** GET /activities/cities */
  getCities(): Observable<string[]> {
    return this.http.get<string[]>(`${API}/activities/cities`).pipe(catchError(() => of([] as string[])));
  }

  /** GET /activities/{id} — tour + operator + itinerary + inclusions; null when not found. */
  getTourDetail(activityId: number): Observable<TourDetail | null> {
    return this.http.get<TourDetail>(`${API}/activities/${activityId}`).pipe(catchError(() => of(null)));
  }

  /** GET /activities/{id}/schedules — future OPEN/FULL slots; re-fetched after every booking. */
  getSchedules(activityId: number): Observable<ActivitySchedule[]> {
    return this.refresh.changes$.pipe(
      switchMap(() =>
        this.http.get<ActivitySchedule[]>(`${API}/activities/${activityId}/schedules`)
          .pipe(catchError(() => of([] as ActivitySchedule[])))
      )
    );
  }

  /* ── Bookings ── */

  /** POST /bookings — with paymentMode the backend pays + confirms atomically. */
  createBooking(req: CheckoutRequest): Observable<Booking> {
    return this.http.post<Booking>(`${API}/bookings`, req).pipe(tap(() => this.refresh.notify()));
  }

  /** GET /bookings/me */
  getMyBookings(): Observable<BookingView[]> {
    return this.refresh.changes$.pipe(
      switchMap(() => this.http.get<BookingView[]>(`${API}/bookings/me`).pipe(catchError(() => of([] as BookingView[]))))
    );
  }

  /** PATCH /bookings/{id}/cancel — releases seats + refunds. */
  cancelBooking(bookingId: number): Observable<Booking> {
    return this.http.patch<Booking>(`${API}/bookings/${bookingId}/cancel`, {}).pipe(tap(() => this.refresh.notify()));
  }

  /* ── Coordination messages ── */

  /** GET /bookings/{id}/messages — polled so replies from the other party appear without reload. */
  getMessages(bookingId: number): Observable<CoordinationMessage[]> {
    return this.refresh.changesOrEvery(MESSAGE_POLL_MS).pipe(
      switchMap(() =>
        this.http.get<CoordinationMessage[]>(`${API}/bookings/${bookingId}/messages`).pipe(catchError(() => of(null)))
      ),
      filter((list): list is CoordinationMessage[] => list !== null),
      distinctUntilChanged((a, b) =>
        a.length === b.length && a[a.length - 1]?.messageId === b[b.length - 1]?.messageId)
    );
  }

  /** POST /bookings/{id}/messages — sender role is taken from the JWT. */
  sendMessage(bookingId: number, messageText: string): Observable<CoordinationMessage> {
    return this.http
      .post<CoordinationMessage>(`${API}/bookings/${bookingId}/messages`, { messageText: messageText.trim() })
      .pipe(tap(() => this.refresh.notify()));
  }
}
