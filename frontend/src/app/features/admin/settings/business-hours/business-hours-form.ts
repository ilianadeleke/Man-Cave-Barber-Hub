import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { EmptyState } from '../../../../shared/components/empty-state/empty-state';
import { FormField } from '../../../../shared/components/form-field/form-field';
import { LoadingState } from '../../../../shared/components/loading-state/loading-state';
import { ShopClosedDate, ShopDay, ShopHoursService, ShopSchedule } from './shop-hours.service';
import { LocalDatePipe } from '../../../../shared/pipes/local-date.pipe';

// The API uses local shop time, regardless of the browser's time zone.
export function shopToday(): string {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Toronto',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date());
  const part = (type: string) => parts.find((p) => p.type === type)?.value;
  return `${part('year')}-${part('month')}-${part('day')}`;
}

function seconds(time: string | null): number {
  if (!time || !/^([01]\d|2[0-3]):[0-5]\d(:[0-5]\d)?$/.test(time)) return NaN;
  const [hours, minutes, secs = 0] = time.split(':').map(Number);
  return hours * 3600 + minutes * 60 + secs;
}

@Component({
  selector: 'app-business-hours-form',
  imports: [TranslatePipe, EmptyState, FormField, LoadingState, LocalDatePipe],
  templateUrl: './business-hours-form.html',
  styleUrl: './business-hours-form.css',
})
export class BusinessHoursForm implements OnInit {
  private readonly api = inject(ShopHoursService);
  readonly days = signal<ShopDay[]>([]);
  readonly dates = signal<ShopClosedDate[]>([]);
  readonly ready = signal(false);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly notice = signal<string | null>(null);
  readonly date = signal('');
  readonly reason = signal('');
  readonly today = shopToday();
  readonly invalid = computed(() => this.days().some((d) => this.invalidDay(d)));

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.clearMessages();
    this.api
      .get()
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (schedule) => {
          this.show(schedule);
          this.ready.set(true);
        },
        error: () => this.error.set('shopHours.errors.load'),
      });
  }

  changeDay(
    dayOfWeek: number,
    changes: Partial<Pick<ShopDay, 'openTime' | 'closeTime' | 'closed'>>,
  ): void {
    this.clearMessages();
    this.days.update((days) =>
      days.map((day) => (day.dayOfWeek === dayOfWeek ? { ...day, ...changes } : day)),
    );
  }

  invalidDay(day: ShopDay): boolean {
    return !day.closed && !(seconds(day.closeTime) > seconds(day.openTime));
  }

  save(): void {
    if (this.busy() || !this.ready()) return;
    this.clearMessages();
    if (this.invalid()) {
      this.error.set('shopHours.errors.times');
      return;
    }
    this.busy.set(true);
    const weeklyHours = this.days().map((day) =>
      day.closed ? { ...day, openTime: null, closeTime: null } : day,
    );
    this.api
      .save(weeklyHours)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (schedule) => {
          this.show(schedule);
          this.notice.set('shopHours.saved');
        },
        error: () => this.error.set('shopHours.errors.save'),
      });
  }

  addDate(): void {
    if (this.busy() || !this.ready()) return;
    this.clearMessages();
    const closedDate = this.date();
    if (!closedDate || closedDate < shopToday()) {
      this.error.set('shopHours.errors.date');
      return;
    }
    if (this.dates().some((d) => d.closedDate === closedDate)) {
      this.error.set('shopHours.errors.duplicate');
      return;
    }
    if (this.reason().trim().length > 255) {
      this.error.set('shopHours.errors.reason');
      return;
    }
    this.busy.set(true);
    this.api
      .addDate({ closedDate, reason: this.reason().trim() || null })
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (date) => {
          this.dates.update((dates) =>
            [...dates, date].sort((a, b) => a.closedDate.localeCompare(b.closedDate)),
          );
          this.date.set('');
          this.reason.set('');
          this.notice.set('shopHours.dateAdded');
        },
        error: (err: unknown) =>
          this.error.set(
            err instanceof HttpErrorResponse && err.status === 409
              ? 'shopHours.errors.duplicate'
              : 'shopHours.errors.add',
          ),
      });
  }

  removeDate(date: string): void {
    if (this.busy() || !this.ready()) return;
    this.clearMessages();
    this.busy.set(true);
    this.api
      .removeDate(date)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: () => {
          this.dates.update((dates) => dates.filter((d) => d.closedDate !== date));
          this.notice.set('shopHours.dateRemoved');
        },
        error: () => this.error.set('shopHours.errors.remove'),
      });
  }

  private show(schedule: ShopSchedule): void {
    this.days.set(schedule.weeklyHours);
    this.dates.set(schedule.closedDates);
  }

  private clearMessages(): void {
    this.error.set(null);
    this.notice.set(null);
  }
}
