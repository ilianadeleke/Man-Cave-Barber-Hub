import { Injectable, inject, signal } from '@angular/core';
import { RedirectCommand, Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { UserRole } from '../auth/authorization.config';
import { AppError } from './app-error';

export type ErrorPage = 'serverError' | 'offline' | 'sessionExpired' | 'accessDenied';

export const ERROR_PAGE_PATHS: Readonly<Record<ErrorPage, string>> = Object.freeze({
  serverError: '/server-error',
  offline: '/offline',
  sessionExpired: '/session-expired',
  accessDenied: '/access-denied',
});

export interface ErrorPageContext {
  // The page the user was on (or going to) when the error happened.
  returnUrl: string;
  // Only for Access denied from the role guard: who the page is for.
  requiredRole: UserRole | null;
  // The failed API call, so it can be found in the logs. Null when no call opened the page.
  status: number | null;
  requestId: string | null;
}

type FailedRequest = Pick<AppError, 'status' | 'requestId'>;

const ERROR_PATHS = new Set(Object.values(ERROR_PAGE_PATHS));

function pathOf(url: string): string {
  return url.split(/[?#]/)[0];
}

@Injectable({ providedIn: 'root' })
export class ErrorPageService {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly state = signal<ErrorPageContext>({
    returnUrl: '/',
    requiredRole: null,
    status: null,
    requestId: null,
  });

  readonly context = this.state.asReadonly();

  open(page: ErrorPage, failure?: FailedRequest): void {
    const path = ERROR_PAGE_PATHS[page];
    if (this.isShowing(path)) return;

    this.state.set({
      returnUrl: this.attemptedUrl(),
      requiredRole: null,
      status: failure?.status ?? null,
      requestId: failure?.requestId ?? null,
    });
    if (page === 'sessionExpired') {
      // The token is no longer accepted: forget the local session so the header shows "Log in".
      this.auth.logout({ openUrl: false }).subscribe();
    }
    void this.router.navigateByUrl(path, { skipLocationChange: true });
  }

  // For route guards: keeps the denied URL in the address bar and shows Access denied.
  accessDenied(deniedUrl: string, requiredRole: UserRole | null): RedirectCommand {
    this.state.set({ returnUrl: deniedUrl, requiredRole, status: null, requestId: null });
    return new RedirectCommand(this.router.parseUrl(ERROR_PAGE_PATHS.accessDenied), {
      skipLocationChange: true,
    });
  }

  retry(): void {
    void this.router.navigateByUrl(this.state().returnUrl);
  }

  private isShowing(path: string): boolean {
    const navigation = this.router.currentNavigation();
    const target = navigation ? this.router.serializeUrl(navigation.extractedUrl) : null;
    return pathOf(this.router.url) === path || (target !== null && pathOf(target) === path);
  }

  // If the request failed during a navigation, "Try again" should finish that navigation.
  private attemptedUrl(): string {
    const navigation = this.router.currentNavigation();
    const url = navigation
      ? this.router.serializeUrl(navigation.finalUrl ?? navigation.extractedUrl)
      : this.router.url;
    return ERROR_PATHS.has(pathOf(url)) ? this.state().returnUrl : url;
  }
}
