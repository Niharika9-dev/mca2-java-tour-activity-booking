import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/services/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'tours' },
  {
    path: 'tours',
    title: 'Explore Tours | J11',
    loadComponent: () => import('./features/tours/tour-catalog.component').then(m => m.TourCatalogComponent)
  },
  {
    path: 'tours/:id',
    title: 'Tour Details | J11',
    loadComponent: () => import('./features/tours/tour-detail.component').then(m => m.TourDetailComponent)
  },
  {
    path: 'my-bookings',
    title: 'My Bookings | J11',
    canActivate: [authGuard],
    data: { roles: ['TRAVELER'] },
    loadComponent: () => import('./features/traveler/my-bookings.component').then(m => m.MyBookingsComponent)
  },
  {
    path: 'operator/dashboard',
    title: 'Operator Dashboard | J11',
    canActivate: [authGuard],
    data: { roles: ['OPERATOR'] },
    loadComponent: () => import('./features/operator/operator-dashboard.component').then(m => m.OperatorDashboardComponent)
  },
  {
    path: 'operator/schedules/:id/manifest',
    title: 'Slot Manifest | J11',
    canActivate: [authGuard],
    data: { roles: ['OPERATOR'] },
    loadComponent: () => import('./features/operator/slot-manifest.component').then(m => m.SlotManifestComponent)
  },
  {
    path: 'admin/moderation',
    title: 'Moderation | J11',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/admin/admin-moderation.component').then(m => m.AdminModerationComponent)
  },
  {
    path: 'login',
    title: 'Sign in | J11',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    title: 'Create account | J11',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent)
  },
  { path: '**', redirectTo: 'tours' }
];
