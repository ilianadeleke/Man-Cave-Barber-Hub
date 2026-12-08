import { HttpErrorResponse } from '@angular/common/http';
import { messageKeyFor } from './error-messages';

export const REQUEST_ID_HEADER = 'X-Request-Id';

export interface AppError {
  status: number;
  code: string;
  messageKey: string;
  fieldErrors: Record<string, string>;
  requestId: string | null;
}

interface BackendErrorBody {
  code?: unknown;
  fieldErrors?: unknown;
  requestId?: unknown;
}

export function isAppError(value: unknown): value is AppError {
  return (
    typeof value === 'object' &&
    value !== null &&
    'messageKey' in value &&
    'status' in value &&
    'code' in value
  );
}

export function toAppError(error: HttpErrorResponse, sentRequestId: string | null = null): AppError {
  const body: BackendErrorBody =
    typeof error.error === 'object' && error.error !== null ? error.error : {};
  const status = error.status;
  const code = typeof body.code === 'string' ? body.code : codeForStatus(status);
  const requestId =
    error.headers?.get(REQUEST_ID_HEADER) ??
    sentRequestId ??
    (typeof body.requestId === 'string' ? body.requestId : null);

  return {
    status,
    code,
    messageKey: messageKeyFor(code, status),
    fieldErrors: isStringRecord(body.fieldErrors) ? body.fieldErrors : {},
    requestId,
  };
}

export function shortReference(requestId: string | null): string | null {
  return requestId ? requestId.replace(/-/g, '').slice(0, 8).toUpperCase() : null;
}

export function newRequestId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}

function codeForStatus(status: number): string {
  if (status === 0) return 'NETWORK';
  if (status === 401) return 'UNAUTHENTICATED';
  if (status === 403) return 'FORBIDDEN';
  if (status === 404) return 'NOT_FOUND';
  if (status === 409) return 'CONFLICT';
  if (status === 400 || status === 422) return 'INVALID_INPUT';
  if (status === 429) return 'TOO_MANY_REQUESTS';
  if (status === 502 || status === 503 || status === 504) return 'UNAVAILABLE';
  return 'UNEXPECTED';
}

function isStringRecord(value: unknown): value is Record<string, string> {
  return (
    typeof value === 'object' &&
    value !== null &&
    Object.values(value).every((v) => typeof v === 'string')
  );
}
