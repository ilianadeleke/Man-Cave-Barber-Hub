import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { PasswordResetService } from '../../../core/auth/password-reset.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { AuthShell } from '../auth-shell/auth-shell';

@Component({
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe, AuthShell, FormInput],
  selector: 'app-forgot-password-page',
  styleUrls: ['../auth-form.css', './forgot-password-page.css'],
  templateUrl: './forgot-password-page.html',
})
export class ForgotPasswordPage {
  private fb = inject(NonNullableFormBuilder);
  private passwordReset = inject(PasswordResetService);
  private route = inject(ActivatedRoute);

  readonly form = this.fb.group({
    email: [
      this.route.snapshot.queryParamMap.get('email') ?? '',
      [AppValidators.notBlank, AppValidators.email, Validators.maxLength(254)],
    ],
  });

  readonly submitting = signal(false);
  readonly formError = signal<string | null>(null);
  readonly sentTo = signal<string | null>(null);

  submit(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const email = this.form.controls.email.value.trim();
    this.submitting.set(true);
    this.passwordReset
      .sendResetEmail(email)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => this.sentTo.set(email),
        error: (error: unknown) => this.formError.set(generalErrorKey(readApiError(error))),
      });
  }
}
