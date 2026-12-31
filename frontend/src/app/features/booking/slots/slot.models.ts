// The "No preference" barber choice, sent as ?barberId=any.
export const NO_PREFERENCE = 'any';

export interface Slot {
  barberId: string;
  barberName: string;
  // HH:mm, shop time
  startTime: string;
  endTime: string;
}

export interface WorkingHours {
  barberId: string;
  startTime: string;
  endTime: string;
}

export interface DaySlots {
  date: string; // yyyy-mm-dd
  workingHours: WorkingHours[]; // empty: shop closed, past or nobody works
  slots: Slot[];
}

export interface WeekSlots {
  serviceId: string;
  serviceName: string;
  durationMinutes: number;
  price: number;
  stepMinutes: number;
  days: DaySlots[];
}

export interface AppointmentRequest {
  serviceId: string;
  barberId: string;
  date: string;
  startTime: string;
}

export interface Appointment {
  appointmentId: string;
  serviceId: string;
  serviceName: string;
  barberId: string;
  barberName: string;
  date: string;
  startTime: string;
  endTime: string;
  durationMinutes: number;
  price: number;
  status: 'BOOKED' | 'CANCELLED';
}

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;

export function isIsoDate(value: string | null): value is string {
  return !!value && ISO_DATE.test(value) && !Number.isNaN(Date.parse(`${value}T00:00:00Z`));
}

// Day arithmetic in UTC, so a daylight-saving change can't skip or repeat a day.
export function addDays(isoDate: string, days: number): string {
  const date = new Date(`${isoDate}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

export function mondayOf(isoDate: string): string {
  const day = new Date(`${isoDate}T00:00:00Z`).getUTCDay(); // 0 = Sunday
  return addDays(isoDate, -((day + 6) % 7));
}

// A Date for display only: the browser shows it in its own time zone, so the clock time stays as given.
export function displayDate(isoDate: string, time = '00:00'): Date {
  return new Date(`${isoDate}T${time}:00`);
}
