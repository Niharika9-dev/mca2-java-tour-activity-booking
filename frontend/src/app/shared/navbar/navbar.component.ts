import { Component, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { map } from 'rxjs/operators';
import { AuthService, DEMO_LOGIN_ENABLED } from '../../core/services/auth.service';
import { UserRole } from '../../core/models/booking.models';

interface NavLink {
  label: string;
  path: string;
  roles: UserRole[] | 'ALL';
}

const NAV_LINKS: NavLink[] = [
  { label: 'Explore Tours', path: '/tours', roles: 'ALL' },
  { label: 'My Bookings', path: '/my-bookings', roles: ['TRAVELER'] },
  { label: 'Operator Dashboard', path: '/operator/dashboard', roles: ['OPERATOR'] },
  { label: 'Moderation', path: '/admin/moderation', roles: ['ADMIN'] }
];

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, RouterLink, RouterLinkActive],
  template: `
    <header class="navbar">
      <div class="navbar__inner">
        <a routerLink="/tours" class="navbar__brand" (click)="menuOpen = false">
          <span class="navbar__logo">J11</span>
          <span class="navbar__name">Yatra<span class="navbar__name-accent">Trails</span></span>
        </a>

        <button class="navbar__toggle" type="button" aria-label="Toggle navigation"
                [attr.aria-expanded]="menuOpen" (click)="menuOpen = !menuOpen">
          <span></span><span></span><span></span>
        </button>

        <nav class="navbar__menu" [class.navbar__menu--open]="menuOpen">
          <a *ngFor="let link of links$ | async" class="navbar__link" [routerLink]="link.path"
             routerLinkActive="navbar__link--active" (click)="menuOpen = false">{{ link.label }}</a>

          <div class="navbar__spacer"></div>

          <div *ngIf="mockEnabled" class="navbar__demo">
            <label for="demo-role" class="navbar__demo-label">Demo as</label>
            <select id="demo-role" class="navbar__demo-select"
                    [value]="(auth.role$ | async) ?? ''" (change)="switchRole($any($event.target).value)">
              <option value="">Guest</option>
              <option *ngFor="let r of roles" [value]="r">{{ r }}</option>
            </select>
          </div>

          <ng-container *ngIf="auth.currentUser$ | async as user; else guest">
            <div class="navbar__user">
              <span class="navbar__avatar">{{ user.fullName.charAt(0) }}</span>
              <span class="navbar__user-info">
                <span class="navbar__user-name">{{ user.fullName }}</span>
                <span class="navbar__user-role">{{ user.role }}</span>
              </span>
            </div>
            <button class="btn btn-sm btn-highlight" type="button" (click)="logout()">Logout</button>
          </ng-container>

          <ng-template #guest>
            <a routerLink="/login" class="btn btn-sm btn-outline navbar__btn-light" (click)="menuOpen = false">Login</a>
            <a routerLink="/register" class="btn btn-sm btn-highlight" (click)="menuOpen = false">Sign up</a>
          </ng-template>
        </nav>
      </div>
    </header>
  `,
  styles: [`
    .navbar { position: sticky; top: 0; z-index: 100; background: var(--color-primary); color: #fff; box-shadow: var(--shadow-md); }
    .navbar__inner { max-width: var(--container-max); margin: 0 auto; height: var(--navbar-h); padding: 0 var(--space-4);
      display: flex; align-items: center; gap: var(--space-4); }
    .navbar__brand { display: flex; align-items: center; gap: var(--space-2); color: #fff; text-decoration: none; }
    .navbar__logo { background: var(--color-highlight); color: #fff; font-weight: 700; font-size: var(--fs-sm);
      padding: 4px 8px; border-radius: var(--radius-sm); }
    .navbar__name { font-family: var(--font-heading); font-size: var(--fs-lg); font-weight: 700; }
    .navbar__name-accent { color: #7fc7d9; }
    .navbar__menu { flex: 1; display: flex; align-items: center; gap: var(--space-2); }
    .navbar__spacer { flex: 1; }
    .navbar__link { color: rgba(255,255,255,.82); padding: 0.45rem 0.8rem; border-radius: var(--radius-md);
      font-size: var(--fs-sm); font-weight: 500; text-decoration: none; transition: background var(--transition), color var(--transition); }
    .navbar__link:hover { color: #fff; background: rgba(255,255,255,.08); text-decoration: none; }
    .navbar__link--active { color: #fff; background: var(--color-accent); }
    .navbar__demo { display: flex; align-items: center; gap: var(--space-2); padding: 4px 8px;
      border: 1px dashed rgba(255,255,255,.35); border-radius: var(--radius-md); }
    .navbar__demo-label { font-size: var(--fs-xs); text-transform: uppercase; letter-spacing: .05em; color: rgba(255,255,255,.7); }
    .navbar__demo-select { background: transparent; color: #fff; border: none; font: inherit; font-size: var(--fs-sm); cursor: pointer; }
    .navbar__demo-select option { color: var(--color-text); }
    .navbar__user { display: flex; align-items: center; gap: var(--space-2); }
    .navbar__avatar { width: 32px; height: 32px; border-radius: 50%; background: var(--color-accent); display: grid;
      place-items: center; font-weight: 700; }
    .navbar__user-info { display: flex; flex-direction: column; line-height: 1.15; }
    .navbar__user-name { font-size: var(--fs-sm); font-weight: 600; max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .navbar__user-role { font-size: 0.65rem; letter-spacing: .06em; color: #7fc7d9; }
    .navbar__btn-light { color: #fff; border-color: rgba(255,255,255,.4); }
    .navbar__btn-light:hover { border-color: #fff; }
    .navbar__toggle { display: none; margin-left: auto; background: none; border: none; padding: 8px; cursor: pointer;
      flex-direction: column; gap: 4px; }
    .navbar__toggle span { display: block; width: 22px; height: 2px; background: #fff; border-radius: 2px; }

    @media (max-width: 900px) {
      .navbar__toggle { display: flex; }
      .navbar__menu { display: none; position: absolute; top: var(--navbar-h); left: 0; right: 0; flex-direction: column;
        align-items: stretch; padding: var(--space-4); background: var(--color-primary); box-shadow: var(--shadow-lg); }
      .navbar__menu--open { display: flex; }
      .navbar__spacer { display: none; }
      .navbar__user { padding: var(--space-2) 0; }
    }
  `]
})
export class NavbarComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly mockEnabled = DEMO_LOGIN_ENABLED;
  readonly roles: UserRole[] = ['TRAVELER', 'OPERATOR', 'ADMIN'];
  menuOpen = false;

  readonly links$ = this.auth.role$.pipe(
    map(role => NAV_LINKS.filter(l => l.roles === 'ALL' || (!!role && l.roles.includes(role))))
  );

  switchRole(role: UserRole | ''): void {
    this.menuOpen = false;
    if (!role) {
      this.auth.logout(false);
      this.router.navigate(['/tours']);
      return;
    }
    this.auth.demoLogin(role).subscribe({
      next: res => this.router.navigate([this.auth.homeRouteFor(res.user.role)]),
      error: err => alert(err?.error?.message ?? 'Demo sign-in failed. Is the backend running?')
    });
  }

  logout(): void {
    this.menuOpen = false;
    this.auth.logout();
  }
}
