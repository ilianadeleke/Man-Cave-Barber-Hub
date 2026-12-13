import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize, take } from 'rxjs';
import { NAME_MAX_LENGTH, toApiLanguage } from '../../../core/auth/account.models';
import { AccountService } from '../../../core/auth/account.service';
import { applyApiFieldErrors, generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { LanguageService } from '../../../core/i18n/language.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { AuthShell } from '../auth-shell/auth-shell';

type PageState = 'loading' | 'form' | 'emailTaken' | 'error';

@Component({
  imports: [ReactiveFormsModule, TranslatePipe, AuthShell, FormInput],
  selector: 'app-complete-profile-page',
  styleUrl: '../auth-form.css',
  templateUrl: './complete-profile-page.html',
})
export class CompleteProfilePage implements OnInit {
  private fb = inject(NonNullableFormBuilder);
  private accountService = inject(AccountService);
  private auth = inject(AuthService);
  private language = inject(LanguageService);
  private router = inject(Router);

  readonly user = toSignal(this.auth.user$);
  readonly state = signal<PageState>('loading');
  readonly submitting = signal(false);
  readonly formError = signal<string | null>(null);

  readonly form = this.fb.group({
    firstName: ['', [AppValidators.notBlank, Validators.maxLength(NAME_MAX_LENGTH)]],
    lastName: ['', [AppValidators.notBlank, Validators.maxLength(NAME_MAX_LENGTH)]],
    phoneNumber: ['', [AppValidators.notBlank, AppValidators.phone]],
  });

  /** Shown read-only: the email comes from Google and is not part of the form. */
  readonly emailDisplay = new FormControl('', { nonNullable: true });

  ngOnInit(): void {
    this.accountService.getMyProfile().subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.prefillFromGoogle();
          this.state.set('form');
        } else if (error instanceof HttpErrorResponse && error.status === 403) {
          // Logged in, but not as a customer (e.g. a barber): nothing to complete here.
          this.router.navigateByUrl('/');
        } else {
          this.formError.set(generalErrorKey(readApiError(error)));
          this.state.set('error');
        }
      },
    });
  }

  submit(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.accountService
      .completeProfile({
        ...this.form.getRawValue(),
        preferredLanguage: toApiLanguage(this.language.current()),
      })
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (profile) => this.router.navigateByUrl(profile.emailVerified ? '/' : '/verify-email'),
        error: (error: unknown) => {
          const apiError = readApiError(error);
          if (apiError.status === 409 && apiError.fieldErrors['email']) {
            this.state.set('emailTaken');
            return;
          }
          const placed = applyApiFieldErrors(this.form, apiError, {
            phoneNumber: 'auth.signup.phoneTaken',
          });
          if (!placed) {
            this.formError.set(generalErrorKey(apiError));
          }
        },
      });
  }

  /** If the email belongs to another account: log out of this Google session and go to the login page. */
  logInWithAnotherAccount(): void {
    this.auth.logout({ logoutParams: { returnTo: `${window.location.origin}/login` } }).subscribe();
  }

  private prefillFromGoogle(): void {
    this.auth.user$.pipe(take(1)).subscribe((user) => {
      this.emailDisplay.setValue(user?.email ?? '');
      this.form.patchValue({
        firstName: user?.given_name ?? '',
        lastName: user?.family_name ?? '',
      });
    });
  }
}
