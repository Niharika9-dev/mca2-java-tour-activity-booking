import { Component, inject } from '@angular/core';
import { NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs/operators';
import { AuthService, DEMO_LOGIN_ENABLED } from '../../core/services/auth.service';
import { UserRole } from '../../core/models/booking.models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [NgIf, NgFor, ReactiveFormsModule, RouterLink],
  template: `
    <section class="container">
      <div class="card card--narrow">
        <h2>Welcome back</h2>
        <p class="text-muted text-sm">Sign in to manage your trips and bookings.</p>

        <div *ngIf="error" class="alert alert-error">{{ error }}</div>

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="form-group">
            <label class="form-label" for="email">Email</label>
            <input id="email" type="email" class="form-control" formControlName="email" autocomplete="email" />
            <span class="form-error" *ngIf="form.controls.email.touched && form.controls.email.invalid">Enter a valid email.</span>
          </div>
          <div class="form-group">
            <label class="form-label" for="password">Password</label>
            <input id="password" type="password" class="form-control" formControlName="password" autocomplete="current-password" />
            <span class="form-error" *ngIf="form.controls.password.touched && form.controls.password.invalid">Password is required.</span>
          </div>
          <button class="btn btn-primary btn-block" type="submit" [disabled]="loading">
            {{ loading ? 'Signing in…' : 'Sign in' }}
          </button>
        </form>

        <div *ngIf="mockEnabled" class="mt-4">
          <p class="text-xs text-muted text-center">Demo mode — jump straight into a role:</p>
          <div class="flex gap-2 flex-wrap" style="justify-content:center">
            <button *ngFor="let r of roles" type="button" class="btn btn-sm btn-outline" (click)="demo(r)">{{ r }}</button>
          </div>
        </div>

        <p class="text-sm text-center mt-4">New here? <a routerLink="/register">Create an account</a></p>
      </div>
    </section>
  `
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly mockEnabled = DEMO_LOGIN_ENABLED;
  readonly roles: UserRole[] = ['TRAVELER', 'OPERATOR', 'ADMIN'];
  loading = false;
  error = '';

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true;
    this.error = '';
    this.auth
      .login(this.form.getRawValue())
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: res => this.redirect(res.user.role),
        error: err => (this.error = err?.error?.message ?? err?.message ?? 'Login failed. Please try again.')
      });
  }

  demo(role: UserRole): void {
    this.loading = true;
    this.error = '';
    this.auth
      .demoLogin(role)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: res => this.redirect(res.user.role),
        error: err => (this.error = err?.error?.message ?? err?.message ?? 'Demo sign-in failed.')
      });
  }

  private redirect(role: UserRole): void {
    const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
    this.router.navigateByUrl(returnUrl || this.auth.homeRouteFor(role));
  }
}
