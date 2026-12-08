import { HttpBackend, HttpClient } from '@angular/common/http';
import { ErrorHandler, Injectable, inject } from '@angular/core';
import { environment } from '../../../environments/environment';
import { REQUEST_ID_HEADER, isAppError, newRequestId } from './app-error';
import { ErrorService } from './error.service';

const MAX_REPORTS_PER_MINUTE = 5;

/**
 * Catches errors nothing else handled (a bug in a component, a failed promise...):
 * shows a generic message to the user and sends the error to the gateway log
 * (POST /api/v1/client-errors) so the team can see it.
 */
@Injectable()
export class GlobalErrorHandler implements ErrorHandler {
  private readonly errors = inject(ErrorService);
  // HttpBackend skips the interceptors, so a failed report can't trigger another report.
  private readonly http = new HttpClient(inject(HttpBackend));
  private reportTimes: number[] = [];

  handleError(error: unknown): void {
    console.error(error);

    // API errors were already shown by the error interceptor.
    if (isAppError(error)) return;

    this.errors.show('errors.unexpected');
    this.report(error);
  }

  private report(error: unknown): void {
    const now = Date.now();
    this.reportTimes = this.reportTimes.filter((time) => now - time < 60_000);
    if (this.reportTimes.length >= MAX_REPORTS_PER_MINUTE) return;
    this.reportTimes.push(now);

    const body = {
      message: error instanceof Error ? `${error.name}: ${error.message}` : String(error),
      stack: error instanceof Error ? (error.stack ?? null) : null,
      // Path only: query strings can contain personal data.
      url: typeof location !== 'undefined' ? location.pathname : null,
    };
    this.http
      .post(`${environment.apiUrl}/client-errors`, body, {
        headers: { [REQUEST_ID_HEADER]: newRequestId() },
      })
      .subscribe({ error: () => undefined });
  }
}
