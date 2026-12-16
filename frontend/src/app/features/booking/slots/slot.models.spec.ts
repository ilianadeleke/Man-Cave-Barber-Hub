import { Slot, addDays, groupByBarber, isIsoDate } from './slot.models';

const slot = (barberId: string, barberName: string, startTime: string): Slot => ({
  barberId,
  barberName,
  startTime,
  endTime: '23:59',
});

describe('slot models', () => {
  it('adds days across months, years and daylight-saving changes', () => {
    expect(addDays('2027-01-31', 1)).toBe('2027-02-01');
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDays('2027-03-14', 1)).toBe('2027-03-15'); // clocks change that night in Toronto
    expect(addDays('2027-01-01', -1)).toBe('2026-12-31');
  });

  it('accepts only real yyyy-mm-dd dates', () => {
    expect(isIsoDate('2027-01-04')).toBe(true);
    expect(isIsoDate('2027-13-01')).toBe(false);
    expect(isIsoDate('04/01/2027')).toBe(false);
    expect(isIsoDate('')).toBe(false);
    expect(isIsoDate(null)).toBe(false);
  });

  it('groups slots by barber, sorted by name, keeping the time order', () => {
    const groups = groupByBarber([
      slot('sam', 'Sam Fade', '10:00'),
      slot('lea', 'Léa Curl', '10:30'),
      slot('sam', 'Sam Fade', '10:30'),
    ]);

    expect(groups.map((g) => g.barberName)).toEqual(['Léa Curl', 'Sam Fade']);
    expect(groups[1].slots.map((s) => s.startTime)).toEqual(['10:00', '10:30']);
  });
});
