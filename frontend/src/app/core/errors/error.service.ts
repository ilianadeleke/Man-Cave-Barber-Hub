import { Injectable, signal } from '@angular/core';
import { AppError } from './app-error';

export interface ErrorNotice {
  id: number;
  messageKey: string;
  requestId: string | null;
}

const MAX_NOTICES = 3;

/**
 * The error messages currently shown in the toast area (app-error-toasts, in app.html).
 * Failed API calls are added automatically by the error interceptor; call show() yourself only
 * for errors that don't come from an HTTP call.
 */
@Injectable({ providedIn: 'root' })
export class ErrorService {
  private nextId = 1;
  private readonly list = signal<ErrorNotice[]>([]);

  readonly notices = this.list.asReadonly();

  /** Shows an error. The same message is never shown twice at once (e.g. 3 calls failing offline). */
  show(error: AppError | string): void {
    const messageKey = typeof error === 'string' ? error : error.messageKey;
    const requestId = typeof error === 'string' ? null : error.requestId;
    if (this.list().some((notice) => notice.messageKey === messageKey)) return;

    this.list.update((notices) =>
      [...notices, { id: this.nextId++, messageKey, requestId }].slice(-MAX_NOTICES),
    );
  }

  dismiss(id: number): void {
    this.list.update((notices) => notices.filter((notice) => notice.id !== id));
  }

  clear(): void {
    this.list.set([]);
  }
}
