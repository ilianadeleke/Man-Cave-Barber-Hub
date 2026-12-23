import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize, switchMap, take } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { AuthShell } from '../auth-shell/auth-shell';

type Notice = 'sent' | 'stillUnverified' | null;

@Component({
  imports: [TranslatePipe, AuthShell],
  selector: 'app-verify-email-page',
  styleUrls: ['../auth-form.css', './verify-email-page.css'],
  templateUrl: './verify-email-page.html',
})
export class VerifyEmailPage {
  private accountService = inject(AccountService);
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  readonly user = toSignal(this.auth.user$);
  readonly busy = signal(false);
  readonly notice = signal<Notice>(null);
  readonly formError = signal<string | null>(null);

  resend(): void {
    this.startAction();
    this.accountService
      .resendVerificationEmail()
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: () => this.notice.set('sent'),
        error: (error: unknown) => {
          // 409: already verified. The token is just out of date, so check again.
          if (error instanceof HttpErrorResponse && error.status === 409) {
            this.checkVerified();
          } else {
            this.formError.set(generalErrorKey(readApiError(error)));
          }
        },
      });
  }

  checkVerified(): void {
    this.startAction();
    this.auth
      .getAccessTokenSilently({ cacheMode: 'off' })
      .pipe(
        switchMap(() => this.auth.user$.pipe(take(1))),
        finalize(() => this.busy.set(false)),
      )
      .subscribe({
        next: (user) => {
          if (user?.email_verified) {
            void this.router.navigateByUrl(this.safeReturnUrl());
          } else {
            this.notice.set('stillUnverified');
          }
        },
        error: () => this.formError.set('auth.errors.generic'),
      });
  }

  private startAction(): void {
    this.busy.set(true);
    this.notice.set(null);
    this.formError.set(null);
  }

  // Only go back to a page of this app (never to another site through the query parameter).
  // returnUrl is the query parameter set by emailVerifiedGuard, e.g. /verify-email?returnUrl=/customer/book
  private safeReturnUrl(): string {
    const url = this.route.snapshot.queryParamMap.get('returnUrl') ?? '/';
    return url.startsWith('/') && !url.startsWith('//') ? url : '/';
  }
}
