import { HttpErrorResponse } from '@angular/common/http';

export interface WorkingDay {
  dayOfWeek: number;
  working: boolean;
  startTime: string | null;
  endTime: string | null;
  breakStart: string | null;
  breakEnd: string | null;
}

export interface TimeOff {
  timeOffId: string;
  startDate: string;
  endDate: string;
  fullDay: boolean;
  startTime: string | null;
  endTime: string | null;
  reason: string | null;
}

export interface Availability {
  barberId: string;
  weeklyHours: WorkingDay[];
  timeOff: TimeOff[];
}

export interface TimeOffRequest {
  startDate: string;
  endDate: string;
  fullDay: boolean;
  startTime: string | null;
  endTime: string | null;
  reason: string | null;
}

export interface ConflictCheck {
  affectedAppointments: number;
}

export interface ShopDay {
  dayOfWeek: number;
  openTime: string | null;
  closeTime: string | null;
  closed: boolean;
}

export interface DayProblem {
  key: string;
  params?: Record<string, unknown>;
  field: 'start' | 'end' | 'break' | 'day';
}

export interface Message {
  key?: string;
  text?: string;
}

export function errorMessage(error: unknown, fallbackKey: string): Message {
  if (
    error instanceof HttpErrorResponse &&
    error.status >= 400 &&
    error.status < 500 &&
    typeof error.error?.message === 'string'
  ) {
    return { text: error.error.message };
  }
  return { key: fallbackKey };
}

export const DEFAULT_BREAK = { start: '13:00', end: '13:30' } as const;

const QUARTER_HOURS = Array.from({ length: 96 }, (_, i) => {
  const hours = String(Math.floor(i / 4)).padStart(2, '0');
  const mins = String((i % 4) * 15).padStart(2, '0');
  return `${hours}:${mins}`;
});

export function timeOptions(current: string | null): string[] {
  return current && !QUARTER_HOURS.includes(current)
    ? [...QUARTER_HOURS, current].sort()
    : QUARTER_HOURS;
}

export function shortTime(time: string | null): string | null {
  return time ? time.slice(0, 5) : null;
}

export function minutes(time: string | null): number {
  if (!time || !/^([01]\d|2[0-3]):[0-5]\d/.test(time)) return NaN;
  const [hours, mins] = time.split(':').map(Number);
  return hours * 60 + mins;
}

export function normalizeDay(day: WorkingDay): WorkingDay {
  return {
    ...day,
    startTime: shortTime(day.startTime),
    endTime: shortTime(day.endTime),
    breakStart: shortTime(day.breakStart),
    breakEnd: shortTime(day.breakEnd),
  };
}

export function isShopOpen(shop: ShopDay | undefined): shop is ShopDay {
  return !!shop && !shop.closed && !!shop.openTime && !!shop.closeTime;
}

export function dayProblem(day: WorkingDay, shop: ShopDay | undefined): DayProblem | null {
  if (!day.working) return null;
  const start = minutes(day.startTime);
  const end = minutes(day.endTime);
  if (Number.isNaN(start) || Number.isNaN(end) || end <= start) {
    return { key: 'availability.errors.timeRange', field: 'end' };
  }
  if (!isShopOpen(shop)) {
    return { key: 'availability.errors.shopClosed', field: 'day' };
  }
  const opens = shortTime(shop.openTime);
  const closes = shortTime(shop.closeTime);
  if (start < minutes(opens)) {
    return { key: 'availability.errors.opensAt', params: { time: opens }, field: 'start' };
  }
  if (end > minutes(closes)) {
    return { key: 'availability.errors.closesAt', params: { time: closes }, field: 'end' };
  }
  if (day.breakStart === null && day.breakEnd === null) return null;
  const breakStart = minutes(day.breakStart);
  const breakEnd = minutes(day.breakEnd);
  if (
    Number.isNaN(breakStart) ||
    Number.isNaN(breakEnd) ||
    breakEnd <= breakStart ||
    breakStart < start ||
    breakEnd > end
  ) {
    return { key: 'availability.errors.break', field: 'break' };
  }
  return null;
}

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
