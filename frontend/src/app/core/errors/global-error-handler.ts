import { HttpBackend, HttpClient, HttpErrorResponse } from '@angular/common/http';
import { ErrorHandler, Injectable, Injector, inject } from '@angular/core';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, catchError, map, of, switchMap, take } from 'rxjs';
import { environment } from '../../../environments/environment';
import { REQUEST_ID_HEADER, newRequestId } from './app-error';
import { ErrorService } from './error.service';

const MAX_REPORTS_PER_MINUTE = 5;
const V8_FRAME = /^\s+at\s/;
const FIREFOX_FRAME = /^[^\s@]*@\S+:\d+:\d+$/;
const AUTH0_SESSION_ERRORS = new Set([
  'login_required',
  'consent_required',
  'interaction_required',
  'missing_refresh_token',
  'invalid_grant',
]);

@Injectable()
export class GlobalErrorHandler implements ErrorHandler {
  private readonly errors = inject(ErrorService);
  private readonly injector = inject(Injector);
  private readonly http = new HttpClient(inject(HttpBackend));
  private reportTimes: number[] = [];

  handleError(error: unknown): void {
    console.error(error);

    if (error instanceof HttpErrorResponse) return;

    if (isAuth0SessionError(error)) {
      this.errors.show('errors.sessionExpired');
      return;
    }

    const requestId = this.report(error);
    this.errors.show('errors.unexpected', requestId);
  }

  private report(error: unknown): string | null {
    const now = Date.now();
    this.reportTimes = this.reportTimes.filter((time) => now - time < 60_000);
    if (this.reportTimes.length >= MAX_REPORTS_PER_MINUTE) return null;
    this.reportTimes.push(now);

    const requestId = newRequestId();

    const body = {
      message: error instanceof Error ? error.name : typeof error,
      stack: error instanceof Error ? stackFrames(error) : null,
      url: typeof location !== 'undefined' ? location.pathname : null,
    };
    this.accessToken().subscribe((token) => {
      const headers: Record<string, string> = { [REQUEST_ID_HEADER]: requestId };
      if (token) headers['Authorization'] = `Bearer ${token}`;
      this.http
        .post(`${environment.apiUrl}/client-errors`, body, { headers })
        .subscribe({ error: () => undefined });
    });
    return requestId;
  }

  private accessToken(): Observable<string | null> {
    const auth = this.authService();
    if (!auth) return of(null);
    return auth.isAuthenticated$.pipe(
      take(1),
      switchMap((loggedIn) => (loggedIn ? auth.getAccessTokenSilently() : of(null))),
      map((token) => token ?? null),
      catchError(() => of(null)),
    );
  }

  private authService(): AuthService | null {
    try {
      return this.injector.get(AuthService, null);
    } catch {
      return null;
    }
  }
}

function isAuth0SessionError(error: unknown): boolean {
  if (typeof error !== 'object' || error === null || !('error' in error)) return false;
  const code = (error as { error: unknown }).error;
  return typeof code === 'string' && AUTH0_SESSION_ERRORS.has(code);
}

function stackFrames(error: Error): string | null {
  if (!error.stack) return null;
  return error.stack
    .split('\n')
    .filter((line) => V8_FRAME.test(line) || FIREFOX_FRAME.test(line))
    .join('\n');
}
