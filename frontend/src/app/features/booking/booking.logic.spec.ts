import {
  dayStatus,
  isMorning,
  minutesOf,
  priceSummary,
  slotAt,
  slotsFor,
  timeChoices,
} from './booking.logic';
import { DaySlots, NO_PREFERENCE } from './slots/slot.models';

// Sam works 10:00-12:00 (10:30 taken), Léa 13:00-14:00 (fully booked).
const tuesday: DaySlots = {
  date: '2027-01-05',
  workingHours: [
    { barberId: 'sam', startTime: '10:00', endTime: '12:00' },
    { barberId: 'lea', startTime: '13:00', endTime: '14:00' },
  ],
  slots: [
    { barberId: 'sam', barberName: 'Sam Fade', startTime: '10:00', endTime: '10:30' },
    { barberId: 'sam', barberName: 'Sam Fade', startTime: '11:00', endTime: '11:30' },
    { barberId: 'sam', barberName: 'Sam Fade', startTime: '11:30', endTime: '12:00' },
  ],
};
const closed: DaySlots = { date: '2027-01-06', workingHours: [], slots: [] };

describe('booking logic', () => {
  it('reads HH:mm as minutes', () => {
    expect(minutesOf('00:00')).toBe(0);
    expect(minutesOf('13:30')).toBe(810);
  });

  it('keeps one barber’s slots, or everyone’s for No preference', () => {
    expect(slotsFor(tuesday, 'sam')).toHaveLength(3);
    expect(slotsFor(tuesday, 'lea')).toHaveLength(0);
    expect(slotsFor(tuesday, NO_PREFERENCE)).toHaveLength(3);
  });

  it('gives each day a status for the chosen barber', () => {
    expect(dayStatus(tuesday, 'sam', '2027-01-04')).toBe('open');
    expect(dayStatus(tuesday, 'lea', '2027-01-04')).toBe('full');
    expect(dayStatus(tuesday, 'max', '2027-01-04')).toBe('off');
    expect(dayStatus(tuesday, NO_PREFERENCE, '2027-01-04')).toBe('open');
    expect(dayStatus(closed, NO_PREFERENCE, '2027-01-04')).toBe('off');
    expect(dayStatus(tuesday, 'sam', '2027-01-06')).toBe('past');
  });

  it('lists every start time of the day and marks the taken ones', () => {
    expect(timeChoices(tuesday, 'sam', 30, 30)).toEqual([
      { time: '10:00', free: true },
      { time: '10:30', free: false },
      { time: '11:00', free: true },
      { time: '11:30', free: true },
    ]);
  });

  it('stops before a service would run past the end of the day', () => {
    expect(timeChoices(tuesday, 'sam', 60, 30).map((c) => c.time)).toEqual([
      '10:00',
      '10:30',
      '11:00',
    ]);
  });

  it('spans everyone’s day for No preference, and nothing on a day off', () => {
    const times = timeChoices(tuesday, NO_PREFERENCE, 30, 30).map((c) => c.time);
    expect(times[0]).toBe('10:00');
    expect(times.at(-1)).toBe('13:30');
    expect(timeChoices(closed, NO_PREFERENCE, 30, 30)).toEqual([]);
  });

  it('splits morning and afternoon at noon', () => {
    expect(isMorning('11:30')).toBe(true);
    expect(isMorning('12:00')).toBe(false);
  });

  it('finds the slot at a time, keeping the barber who was already picked', () => {
    const day: DaySlots = {
      ...tuesday,
      slots: [
        { barberId: 'zoe', barberName: 'Zoé Blade', startTime: '10:00', endTime: '10:30' },
        { barberId: 'sam', barberName: 'Sam Fade', startTime: '10:00', endTime: '10:30' },
      ],
    };
    expect(slotAt(day, NO_PREFERENCE, '10:00')?.barberId).toBe('sam'); // first by name
    expect(slotAt(day, NO_PREFERENCE, '10:00', 'zoe')?.barberId).toBe('zoe');
    expect(slotAt(day, 'zoe', '10:00')?.barberId).toBe('zoe');
    expect(slotAt(day, 'sam', '11:00')).toBeNull();
  });

  it('adds GST and QST rounded to the cent', () => {
    expect(priceSummary(30, { gstRate: 5, qstRate: 9.975 })).toEqual({
      subtotal: 30,
      gst: 1.5,
      qst: 2.99,
      total: 34.49,
    });
    expect(priceSummary(35, { gstRate: 5, qstRate: 9.975 }).total).toBe(40.24);
  });

  it('shows only the price before tax when no rates are saved', () => {
    expect(priceSummary(30, null)).toEqual({ subtotal: 30, gst: null, qst: null, total: 30 });
  });
});
