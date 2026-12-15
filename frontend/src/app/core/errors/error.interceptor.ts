import {
  HttpContext,
  HttpContextToken,
  HttpErrorResponse,
  HttpInterceptorFn,
} from '@angular/common/http';
import { Injector, inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthorizationService } from '../auth/authorization.service';
import { REQUEST_ID_HEADER, newRequestId, toAppError } from './app-error';
import { ErrorPage, ErrorPageService } from './error-pages';
import { ErrorService } from './error.service';

export const SILENT_ERRORS = new HttpContextToken<boolean>(() => false);

// The caller shows its own error message: no toast and no error page (except Session expired).
export function silentErrors(context = new HttpContext()): HttpContext {
  return context.set(SILENT_ERRORS, true);
}

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(environment.apiUrl)) return next(req);

  const errors = inject(ErrorService);
  // Resolved only when a request fails, to keep the Router and Auth0 out of the HTTP setup.
  const injector = inject(Injector);
  const requestId = req.headers.get(REQUEST_ID_HEADER) ?? newRequestId();

  return next(req.clone({ setHeaders: { [REQUEST_ID_HEADER]: requestId } })).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        const silent = req.context.get(SILENT_ERRORS);
        const loggedIn = () => injector.get(AuthorizationService).state().authenticated;
        const page = errorPageFor(error.status, silent, loggedIn);

        if (page) {
          injector.get(ErrorPageService).open(page, toAppError(error, requestId));
        } else if (!silent) {
          errors.show(toAppError(error, requestId));
        }
      }
      return throwError(() => error);
    }),
  );
};

function errorPageFor(status: number, silent: boolean, loggedIn: () => boolean): ErrorPage | null {
  // An expired session can't be fixed on the page, even when the caller handles its own errors.
  if (status === 401) return loggedIn() ? 'sessionExpired' : null;
  if (silent) return null;
  if (status === 0) return 'offline';
  if (status === 403) return 'accessDenied';
  if (status >= 500) return 'serverError';
  return null;
}
