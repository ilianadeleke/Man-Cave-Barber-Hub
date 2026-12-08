import { HttpErrorResponse } from '@angular/common/http';
import { messageKeyFor } from './error-messages';

export const REQUEST_ID_HEADER = 'X-Request-Id';

/**
 * The one error shape every component receives from a failed API call (see error.interceptor.ts).
 * Show `messageKey` with the translate pipe, and `requestId` as the reference for support.
 */
export interface AppError {
  /** HTTP status, or 0 when the server could not be reached. */
  status: number;
  /** Code from the backend (NOT_FOUND, SLOT_TAKEN...) or derived from the status. */
  code: string;
  /** i18n key of the message to show, already chosen from the code and status. */
  messageKey: string;
  /** Field name to backend validation message (SEC-01 shows these next to each field). */
  fieldErrors: Record<string, string>;
  /** Same ID as in the server logs, or null if unknown. */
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

/** Converts an HttpErrorResponse (from any service or the gateway) into an AppError. */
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

/** Short version of the request ID shown to users, e.g. "3F2B8C1E". Enough to find it in the logs. */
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
