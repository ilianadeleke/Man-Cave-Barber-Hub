import { TaxRates } from '../../core/billing/tax-rates.service';
import { DaySlots, NO_PREFERENCE, Slot } from './slots/slot.models';

export type DayStatus = 'past' | 'off' | 'full' | 'open';

export interface TimeChoice {
  time: string; // HH:mm
  free: boolean;
}

export interface PriceSummary {
  subtotal: number;
  gst: number | null;
  qst: number | null;
  total: number;
}

const NOON = 12 * 60;

export function minutesOf(time: string): number {
  const [hours, minutes] = time.split(':').map(Number);
  return hours * 60 + minutes;
}

function timeOf(minutes: number): string {
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;
}

// barberId: a barber's id, or NO_PREFERENCE for everyone.
export function slotsFor(day: DaySlots, barberId: string): Slot[] {
  return barberId === NO_PREFERENCE ? day.slots : day.slots.filter((s) => s.barberId === barberId);
}

export function dayStatus(day: DaySlots, barberId: string, today: string): DayStatus {
  if (day.date < today) return 'past';
  const working =
    barberId === NO_PREFERENCE
      ? day.workingHours
      : day.workingHours.filter((h) => h.barberId === barberId);
  if (working.length === 0) return 'off';
  return slotsFor(day, barberId).length === 0 ? 'full' : 'open';
}

// Every start time in the barber's day (or everyone's, for No preference), free or not, so taken times
// show as crossed out instead of disappearing.
export function timeChoices(
  day: DaySlots,
  barberId: string,
  durationMinutes: number,
  stepMinutes: number,
): TimeChoice[] {
  const working =
    barberId === NO_PREFERENCE
      ? day.workingHours
      : day.workingHours.filter((h) => h.barberId === barberId);
  if (working.length === 0) return [];
  const start = Math.min(...working.map((h) => minutesOf(h.startTime)));
  const end = Math.max(...working.map((h) => minutesOf(h.endTime)));
  const free = new Set(slotsFor(day, barberId).map((s) => s.startTime));

  const choices: TimeChoice[] = [];
  const first = Math.ceil(start / stepMinutes) * stepMinutes;
  for (let minute = first; minute + durationMinutes <= end; minute += stepMinutes) {
    const time = timeOf(minute);
    choices.push({ time, free: free.has(time) });
  }
  return choices;
}

export function isMorning(time: string): boolean {
  return minutesOf(time) < NOON;
}

// The slot for a time. For No preference, the preferred barber if still free, else the first by name.
export function slotAt(
  day: DaySlots,
  barberId: string,
  time: string,
  preferredBarberId?: string,
): Slot | null {
  const atTime = slotsFor(day, barberId).filter((s) => s.startTime === time);
  return (
    atTime.find((s) => s.barberId === preferredBarberId) ??
    [...atTime].sort((a, b) => a.barberName.localeCompare(b.barberName)).at(0) ??
    null
  );
}

// Taxes rounded to the cent like on the invoice. Without saved rates, only the price before tax.
export function priceSummary(price: number, rates: TaxRates | null): PriceSummary {
  if (!rates) return { subtotal: price, gst: null, qst: null, total: price };
  const gst = roundCents((price * rates.gstRate) / 100);
  const qst = roundCents((price * rates.qstRate) / 100);
  return { subtotal: price, gst, qst, total: roundCents(price + gst + qst) };
}

function roundCents(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}
