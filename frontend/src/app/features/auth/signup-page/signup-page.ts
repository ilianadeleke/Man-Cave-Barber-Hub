import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import {
  NAME_MAX_LENGTH,
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
  PHONE_PATTERN,
  toApiLanguage,
} from '../../../core/auth/account.models';
import { AccountService } from '../../../core/auth/account.service';
import {
  applyApiFieldErrors,
  fieldError,
  generalErrorKey,
  readApiError,
} from '../../../core/auth/form-errors';
import { LanguageService } from '../../../core/i18n/language.service';
import { AuthShell } from '../auth-shell/auth-shell';

@Component({
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe, AuthShell],
  selector: 'app-signup-page',
  styleUrls: ['../auth-form.css', './signup-page.css'],
  templateUrl: './signup-page.html',
})
export class SignupPage {
  private fb = inject(NonNullableFormBuilder);
  private accountService = inject(AccountService);
  private auth = inject(AuthService);
  private language = inject(LanguageService);

  readonly form = this.fb.group({
    firstName: ['', [Validators.required, Validators.maxLength(NAME_MAX_LENGTH)]],
    lastName: ['', [Validators.required, Validators.maxLength(NAME_MAX_LENGTH)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    phoneNumber: ['', [Validators.required, Validators.pattern(PHONE_PATTERN)]],
    password: [
      '',
      [
        Validators.required,
        Validators.minLength(PASSWORD_MIN_LENGTH),
        Validators.maxLength(PASSWORD_MAX_LENGTH),
      ],
    ],
  });

  readonly submitting = signal(false);
  readonly formError = signal<string | null>(null);
  readonly createdEmail = signal<string | null>(null);

  // Components are OnPush by default: this signal makes the template follow the form's state.
  private readonly formState = toSignal(this.form.events);

  readonly errors = computed(() => {
    this.formState();
    const c = this.form.controls;
    return {
      firstName: fieldError(c.firstName),
      lastName: fieldError(c.lastName),
      email: fieldError(c.email),
      phoneNumber: fieldError(c.phoneNumber),
      password: fieldError(c.password),
    };
  });

  readonly emailTaken = computed(() => this.errors().email?.key === 'auth.signup.emailTaken');

  submit(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.accountService
      .signUp({
        ...this.form.getRawValue(),
        preferredLanguage: toApiLanguage(this.language.current()),
      })
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (profile) => this.createdEmail.set(profile.email),
        error: (error: unknown) => {
          const apiError = readApiError(error);
          const placed = applyApiFieldErrors(this.form, apiError, {
            email: 'auth.signup.emailTaken',
            phoneNumber: 'auth.signup.phoneTaken',
          });
          if (!placed) {
            this.formError.set(generalErrorKey(apiError));
          }
        },
      });
  }

  /** Google accounts are created by Auth0; the customer then adds their phone on /signup/complete. */
  signUpWithGoogle(): void {
    this.auth
      .loginWithRedirect({
        appState: { target: '/signup/complete' },
        authorizationParams: {
          connection: 'google-oauth2',
          screen_hint: 'signup',
          ui_locales: this.language.current(),
        },
      })
      .subscribe();
  }
}
