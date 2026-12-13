import { Injectable, signal } from '@angular/core';
import { AppError } from './app-error';

export interface ErrorNotice {
  id: number;
  messageKey: string;
  message: string | null;
  requestId: string | null;
}

const MAX_NOTICES = 3;

@Injectable({ providedIn: 'root' })
export class ErrorService {
  private nextId = 1;
  private readonly list = signal<ErrorNotice[]>([]);

  readonly notices = this.list.asReadonly();

  show(error: AppError | string, requestId: string | null = null): void {
    const notice =
      typeof error === 'string'
        ? { messageKey: error, message: null, requestId }
        : { messageKey: error.messageKey, message: error.message, requestId: error.requestId };
    const text = notice.message ?? notice.messageKey;
    const existing = this.list().find((n) => (n.message ?? n.messageKey) === text);
    if (existing) {
      if (notice.requestId) {
        this.list.update((notices) =>
          notices.map((n) => (n.id === existing.id ? { ...n, requestId: notice.requestId } : n)),
        );
      }
      return;
    }

    this.list.update((notices) =>
      [...notices, { id: this.nextId++, ...notice }].slice(-MAX_NOTICES),
    );
  }

  dismiss(id: number): void {
    this.list.update((notices) => notices.filter((notice) => notice.id !== id));
  }

  clear(): void {
    this.list.set([]);
  }
}
