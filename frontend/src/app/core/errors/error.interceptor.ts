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

export const SILENT_ERRORS = new HttpContextToken<boolean>(() => false);

export function silentErrors(context = new HttpContext()): HttpContext {
  return context.set(SILENT_ERRORS, true);
}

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
