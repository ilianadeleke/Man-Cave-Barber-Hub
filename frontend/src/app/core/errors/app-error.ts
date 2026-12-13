import { HttpErrorResponse } from '@angular/common/http';
import { messageKeyFor } from './error-messages';

export const REQUEST_ID_HEADER = 'X-Request-Id';

export interface AppError {
  status: number;
  messageKey: string;
  message: string | null;
  fieldErrors: Record<string, string>;
  requestId: string | null;
}

interface BackendErrorBody {
  message?: unknown;
  fieldErrors?: unknown;
  requestId?: unknown;
}

export function toAppError(
  error: HttpErrorResponse,
  sentRequestId: string | null = null,
): AppError {
  const body: BackendErrorBody =
    typeof error.error === 'object' && error.error !== null ? error.error : {};
  const fromService = typeof body.message === 'string' && 'fieldErrors' in body;
  const requestId =
    error.headers?.get(REQUEST_ID_HEADER) ??
    sentRequestId ??
    (typeof body.requestId === 'string' ? body.requestId : null);

  return {
    status: error.status,
    messageKey: messageKeyFor(error.status),
    message: fromService && error.status < 500 ? (body.message as string) : null,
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

function isStringRecord(value: unknown): value is Record<string, string> {
  return (
    typeof value === 'object' &&
    value !== null &&
    Object.values(value).every((v) => typeof v === 'string')
  );
}
