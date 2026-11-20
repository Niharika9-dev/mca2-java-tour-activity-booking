import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

const API = environment.apiUrl;
const PUBLIC_ENDPOINTS = [`${API}/auth/login`, `${API}/auth/register`];

/**
 * Attaches `Authorization: Bearer <jwt>` (from localStorage) to every J11 API call except
 * login/register, and normalises errors so components can always read `err.error.message`:
 *  - 0   (server down / CORS)  -> friendly "cannot reach server" message
 *  - 401 (expired / invalid)   -> clear session, redirect to /login?returnUrl=…
 *  - 403 (wrong role)          -> back to the user's home route
 */
export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const isApiCall = req.url.startsWith(API);
  const isPublic = PUBLIC_ENDPOINTS.some(p => req.url.startsWith(p));
  const token = auth.token;

  const authReq =
    token && isApiCall && !isPublic
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(authReq).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse) || !isApiCall) {
        return throwError(() => err);
      }

      if (err.status === 0) {
        return throwError(() => new HttpErrorResponse({
          status: 0,
          url: err.url ?? undefined,
          error: { status: 0, message: 'Cannot reach the J11 server. Please check that the backend is running on port 8080.' }
        }));
      }

      if (!isPublic && err.status === 401 && token) {
        auth.logout(false);
        if (!router.url.startsWith('/login')) {
          router.navigate(['/login'], { queryParams: { returnUrl: router.url } });
        }
      } else if (!isPublic && err.status === 403 && req.method === 'GET') {
        router.navigate([auth.homeRouteFor(auth.currentUser?.role)]);
      }
      return throwError(() => err);
    })
  );
};
