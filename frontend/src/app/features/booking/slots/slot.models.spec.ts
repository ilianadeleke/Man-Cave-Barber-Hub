import { addDays, displayDate, isIsoDate, mondayOf } from './slot.models';

describe('slot models', () => {
  it('accepts only real yyyy-mm-dd dates', () => {
    expect(isIsoDate('2027-01-04')).toBe(true);
    expect(isIsoDate('2027-1-4')).toBe(false);
    expect(isIsoDate('2027-13-40')).toBe(false);
    expect(isIsoDate('')).toBe(false);
    expect(isIsoDate(null)).toBe(false);
  });

  it('adds days across months, years and the daylight-saving change', () => {
    expect(addDays('2027-01-04', 7)).toBe('2027-01-11');
    expect(addDays('2026-12-28', 7)).toBe('2027-01-04');
    expect(addDays('2027-03-08', -7)).toBe('2027-03-01');
    expect(addDays('2027-03-14', 1)).toBe('2027-03-15'); // DST starts on the 14th in Québec
  });

  it('finds the Monday of a week', () => {
    expect(mondayOf('2027-01-04')).toBe('2027-01-04'); // a Monday
    expect(mondayOf('2027-01-06')).toBe('2027-01-04');
    expect(mondayOf('2027-01-10')).toBe('2027-01-04'); // Sunday ends the week
  });

  it('keeps the clock time as given for display', () => {
    const date = displayDate('2027-01-05', '13:30');
    expect([date.getFullYear(), date.getMonth(), date.getDate()]).toEqual([2027, 0, 5]);
    expect([date.getHours(), date.getMinutes()]).toEqual([13, 30]);
  });
});
