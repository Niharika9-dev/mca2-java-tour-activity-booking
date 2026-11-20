import { Component, inject } from '@angular/core';
import { NgIf } from '@angular/common';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs/operators';
import { AuthService } from '../../core/services/auth.service';
import { RegisterRequest } from '../../core/models/booking.models';

const passwordsMatch = (group: AbstractControl): ValidationErrors | null =>
  group.get('password')?.value === group.get('confirmPassword')?.value ? null : { mismatch: true };

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [NgIf, ReactiveFormsModule, RouterLink],
  template: `
    <section class="container">
      <div class="card card--narrow">
        <h2>Create your account</h2>
        <p class="text-muted text-sm">Book experiences or list your own tours.</p>

        <div *ngIf="error" class="alert alert-error">{{ error }}</div>

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="form-group">
            <label class="form-label">I am a</label>
            <div class="flex gap-3">
              <label class="flex items-center gap-2 text-sm"><input type="radio" formControlName="role" value="TRAVELER" /> Traveler</label>
              <label class="flex items-center gap-2 text-sm"><input type="radio" formControlName="role" value="OPERATOR" /> Tour Operator</label>
            </div>
          </div>
          <div class="form-group">
            <label class="form-label" for="fullName">Full name</label>
            <input id="fullName" class="form-control" formControlName="fullName" autocomplete="name" />
            <span class="form-error" *ngIf="form.controls.fullName.touched && form.controls.fullName.invalid">Name is required (min 3 chars).</span>
          </div>
          <div class="form-group">
            <label class="form-label" for="email">Email</label>
            <input id="email" type="email" class="form-control" formControlName="email" autocomplete="email" />
            <span class="form-error" *ngIf="form.controls.email.touched && form.controls.email.invalid">Enter a valid email.</span>
          </div>
          <div class="form-group">
            <label class="form-label" for="phone">Mobile (+91)</label>
            <input id="phone" type="tel" class="form-control" formControlName="phone" placeholder="9876543210" autocomplete="tel" />
            <span class="form-error" *ngIf="form.controls.phone.touched && form.controls.phone.invalid">Enter a valid 10-digit Indian mobile number.</span>
          </div>
          <div class="grid grid-2" style="gap:var(--space-3)">
            <div class="form-group">
              <label class="form-label" for="password">Password</label>
              <input id="password" type="password" class="form-control" formControlName="password" autocomplete="new-password" />
            </div>
            <div class="form-group">
              <label class="form-label" for="confirmPassword">Confirm</label>
              <input id="confirmPassword" type="password" class="form-control" formControlName="confirmPassword" autocomplete="new-password" />
            </div>
          </div>
          <span class="form-error" *ngIf="form.controls.password.touched && form.controls.password.invalid">Password must be at least 8 characters.</span>
          <span class="form-error" *ngIf="form.controls.confirmPassword.touched && form.hasError('mismatch')">Passwords do not match.</span>

          <button class="btn btn-highlight btn-block mt-4" type="submit" [disabled]="loading">
            {{ loading ? 'Creating account…' : 'Create account' }}
          </button>
        </form>

        <p class="text-sm text-center mt-4">Already registered? <a routerLink="/login">Sign in</a></p>
      </div>
    </section>
  `
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  loading = false;
  error = '';

  readonly form = this.fb.nonNullable.group(
    {
      role: this.fb.nonNullable.control<RegisterRequest['role']>('TRAVELER'),
      fullName: ['', [Validators.required, Validators.minLength(3)]],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required, Validators.pattern(/^[6-9]\d{9}$/)]],
      password: ['', [Validators.required, Validators.minLength(8)]],
      confirmPassword: ['', Validators.required]
    },
    { validators: passwordsMatch }
  );

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { confirmPassword, phone, ...rest } = this.form.getRawValue();
    const payload: RegisterRequest = { ...rest, phone: `+91${phone}` };

    this.loading = true;
    this.error = '';
    this.auth
      .register(payload)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: res => this.router.navigateByUrl(this.auth.homeRouteFor(res.user.role)),
        error: err => (this.error = err?.error?.message ?? err?.message ?? 'Registration failed. Please try again.')
      });
  }
}
