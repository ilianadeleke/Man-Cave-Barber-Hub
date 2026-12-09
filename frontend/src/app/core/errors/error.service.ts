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

  show(error: AppError | string): void {
    const notice =
      typeof error === 'string'
        ? { messageKey: error, message: null, requestId: null }
        : { messageKey: error.messageKey, message: error.message, requestId: error.requestId };
    const text = notice.message ?? notice.messageKey;
    if (this.list().some((n) => (n.message ?? n.messageKey) === text)) return;

    this.list.update((notices) => [...notices, { id: this.nextId++, ...notice }].slice(-MAX_NOTICES));
  }

  dismiss(id: number): void {
    this.list.update((notices) => notices.filter((notice) => notice.id !== id));
  }

  clear(): void {
    this.list.set([]);
  }
}
