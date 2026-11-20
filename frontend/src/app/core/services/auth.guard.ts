import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router, RouterStateSnapshot } from '@angular/router';
import { UserRole } from '../models/booking.models';
import { AuthService } from './auth.service';

/**
 * Usage: `canActivate: [authGuard], data: { roles: ['OPERATOR'] }`
 * No `roles` → any authenticated user.
 */
export const authGuard: CanActivateFn = (route: ActivatedRouteSnapshot, state: RouterStateSnapshot) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const roles = (route.data?.['roles'] as UserRole[] | undefined) ?? [];

  if (!auth.isLoggedIn()) {
    auth.logout(false);
    return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  }

  if (roles.length && !auth.hasRole(...roles)) {
    return router.createUrlTree([auth.homeRouteFor(auth.currentUser?.role)]);
  }

  return true;
};

/** Keeps signed-in users away from /login and /register. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? router.createUrlTree([auth.homeRouteFor(auth.currentUser?.role)]) : true;
};
