import {
  HttpContext,
  HttpContextToken,
  HttpErrorResponse,
  HttpInterceptorFn,
} from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { REQUEST_ID_HEADER, newRequestId, toAppError } from './app-error';
import { ErrorService } from './error.service';

/** Set on a request to handle its error yourself (e.g. with app-error-banner) instead of a toast. */
export const SILENT_ERRORS = new HttpContextToken<boolean>(() => false);

/** `this.http.post(url, body, { context: silentErrors() })` */
export function silentErrors(context = new HttpContext()): HttpContext {
  return context.set(SILENT_ERRORS, true);
}

/**
 * For every call to our API:
 * - sends an X-Request-Id, so the error message, the gateway and the service logs share one ID;
 * - on failure, shows a toast (unless silentErrors() is set) and rethrows the error as an AppError,
 *   so your error callback always gets the same shape: `error: (e: AppError) => ...`.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(environment.apiUrl)) return next(req);

  const errors = inject(ErrorService);
  const requestId = req.headers.get(REQUEST_ID_HEADER) ?? newRequestId();

  return next(req.clone({ setHeaders: { [REQUEST_ID_HEADER]: requestId } })).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) return throwError(() => error);

      const appError = toAppError(error, requestId);
      if (!req.context.get(SILENT_ERRORS)) errors.show(appError);
      return throwError(() => appError);
    }),
  );
};
