// The "No preference" choice in step 2, sent as ?barberId=any.
export const NO_PREFERENCE = 'any';

export interface Slot {
  barberId: string;
  barberName: string;
  // HH:mm, shop time
  startTime: string;
  endTime: string;
}

export interface SlotsResponse {
  date: string; // yyyy-mm-dd
  serviceId: string;
  serviceName: string;
  durationMinutes: number;
  slots: Slot[];
}

export interface SlotGroup {
  barberId: string;
  barberName: string;
  slots: Slot[];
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

// A Date for display only: the browser shows it in its own time zone, so the clock time stays as given.
export function displayDate(isoDate: string, time = '00:00'): Date {
  return new Date(`${isoDate}T${time}:00`);
}

// One group per barber, by name, keeping each barber's slots in time order.
export function groupByBarber(slots: Slot[]): SlotGroup[] {
  const groups = new Map<string, SlotGroup>();
  for (const slot of slots) {
    let group = groups.get(slot.barberId);
    if (!group) {
      group = { barberId: slot.barberId, barberName: slot.barberName, slots: [] };
      groups.set(slot.barberId, group);
    }
    group.slots.push(slot);
  }
  return [...groups.values()].sort((a, b) => a.barberName.localeCompare(b.barberName));
}
