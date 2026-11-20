import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, of, throwError } from 'rxjs';
import { delay, map, tap } from 'rxjs/operators';
import { AuthResponse, LoginRequest, RegisterRequest, User, UserRole } from '../models/booking.models';
import { environment } from '../../../environments/environment';

const TOKEN_KEY = 'j11.jwtToken';
const USER_KEY = 'j11.user';
const API_BASE = `${environment.apiUrl}/auth`;

/** Driven by environment.useMockApi (false = live Spring Boot /api/v1/auth). */
export const USE_MOCK_AUTH = environment.useMockApi;

/** Show the one-click "Demo as" role switcher (mock mode, or dev builds with seeded accounts). */
export const DEMO_LOGIN_ENABLED = environment.useMockApi || environment.demoLogin.enabled;

const DEMO_EMAILS: Record<UserRole, string> = {
  TRAVELER: 'traveler@j11.in',
  OPERATOR: 'operator@j11.in',
  ADMIN: 'admin@j11.in'
};

const MOCK_USERS: Record<UserRole, User> = {
  TRAVELER: { userId: 101, fullName: 'Aarav Sharma', email: 'traveler@j11.in', phone: '+91 98765 43210', role: 'TRAVELER' },
  OPERATOR: { userId: 201, fullName: 'Ganga Trails Adventures', email: 'operator@j11.in', phone: '+91 99887 76655', role: 'OPERATOR' },
  ADMIN: { userId: 1, fullName: 'Platform Admin', email: 'admin@j11.in', role: 'ADMIN' }
};

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly userSubject = new BehaviorSubject<User | null>(this.restoreUser());
  readonly currentUser$: Observable<User | null> = this.userSubject.asObservable();
  readonly isLoggedIn$: Observable<boolean> = this.currentUser$.pipe(map(u => !!u));
  readonly role$: Observable<UserRole | null> = this.currentUser$.pipe(map(u => u?.role ?? null));

  get currentUser(): User | null {
    return this.userSubject.value;
  }

  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  isLoggedIn(): boolean {
    return !!this.currentUser && !!this.token && !this.isTokenExpired(this.token);
  }

  hasRole(...roles: UserRole[]): boolean {
    const user = this.currentUser;
    return !!user && this.isLoggedIn() && (roles.length === 0 || roles.includes(user.role));
  }

  homeRouteFor(role: UserRole | null | undefined): string {
    switch (role) {
      case 'OPERATOR': return '/operator/dashboard';
      case 'ADMIN': return '/admin/moderation';
      case 'TRAVELER': return '/my-bookings';
      default: return '/tours';
    }
  }

  login(credentials: LoginRequest): Observable<AuthResponse> {
    if (USE_MOCK_AUTH) {
      const match = (Object.values(MOCK_USERS) as User[]).find(
        u => u.email.toLowerCase() === credentials.email.trim().toLowerCase()
      );
      if (!match || !credentials.password) {
        return throwError(() => ({ status: 401, message: 'Invalid email or password' }));
      }
      return of(this.buildMockResponse(match)).pipe(delay(400), tap(res => this.persistSession(res)));
    }

    return this.http
      .post<AuthResponse>(`${API_BASE}/login`, credentials)
      .pipe(tap(res => this.persistSession(res)));
  }

  register(payload: RegisterRequest): Observable<AuthResponse> {
    if (USE_MOCK_AUTH) {
      const user: User = {
        userId: Math.floor(Math.random() * 9000) + 1000,
        fullName: payload.fullName,
        email: payload.email,
        phone: payload.phone,
        role: payload.role
      };
      return of(this.buildMockResponse(user)).pipe(delay(400), tap(res => this.persistSession(res)));
    }

    return this.http
      .post<AuthResponse>(`${API_BASE}/register`, payload)
      .pipe(tap(res => this.persistSession(res)));
  }

  /**
   * One-click demo sign-in. Mock mode: instant fake session. Live mode: real
   * POST /auth/login with the seeded account for that role.
   */
  demoLogin(role: UserRole): Observable<AuthResponse> {
    if (USE_MOCK_AUTH) {
      return of(this.mockLogin(role));
    }
    return this.login({ email: DEMO_EMAILS[role], password: environment.demoLogin.password });
  }

  /** Instant demo switch between Traveler / Operator / Admin views. */
  mockLogin(role: UserRole): AuthResponse {
    const res = this.buildMockResponse(MOCK_USERS[role]);
    this.persistSession(res);
    return res;
  }

  logout(redirect = true): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.userSubject.next(null);
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  private persistSession(res: AuthResponse): void {
    localStorage.setItem(TOKEN_KEY, res.jwtToken);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    this.userSubject.next(res.user);
  }

  private restoreUser(): User | null {
    try {
      const token = localStorage.getItem(TOKEN_KEY);
      const raw = localStorage.getItem(USER_KEY);
      if (!token || !raw || this.isTokenExpired(token)) {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        return null;
      }
      return JSON.parse(raw) as User;
    } catch {
      return null;
    }
  }

  private isTokenExpired(token: string): boolean {
    const payload = this.decodePayload(token);
    if (!payload || typeof payload['exp'] !== 'number') {
      return false;
    }
    return Date.now() >= (payload['exp'] as number) * 1000;
  }

  private decodePayload(token: string): Record<string, unknown> | null {
    const parts = token.split('.');
    if (parts.length !== 3) {
      return null;
    }
    try {
      const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      return JSON.parse(atob(base64));
    } catch {
      return null;
    }
  }

  private buildMockResponse(user: User): AuthResponse {
    const encode = (obj: object) =>
      btoa(JSON.stringify(obj)).replace(/=+$/, '').replace(/\+/g, '-').replace(/\//g, '_');
    const nowSec = Math.floor(Date.now() / 1000);
    const expiresIn = 60 * 60 * 8;
    const jwtToken = [
      encode({ alg: 'none', typ: 'JWT' }),
      encode({ sub: user.email, uid: user.userId, role: user.role, iat: nowSec, exp: nowSec + expiresIn }),
      'mock-signature'
    ].join('.');
    return { jwtToken, tokenType: 'Bearer', expiresIn, user };
  }
}
