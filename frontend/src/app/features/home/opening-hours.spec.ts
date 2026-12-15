import { ShopDay } from '../admin/settings/business-hours/shop-hours.service';
import { formatShopTime, groupOpeningHours } from './opening-hours';

const open = (dayOfWeek: number, openTime = '10:00', closeTime = '19:00'): ShopDay => ({
  dayOfWeek,
  openTime,
  closeTime,
  closed: false,
});
const closed = (dayOfWeek: number): ShopDay => ({
  dayOfWeek,
  openTime: null,
  closeTime: null,
  closed: true,
});

describe('formatShopTime', () => {
  it('drops the seconds in English', () => {
    expect(formatShopTime('09:30:00', 'en')).toBe('09:30');
  });

  it('uses the Quebec format in French', () => {
    expect(formatShopTime('09:30:00', 'fr')).toBe('9 h 30');
  });
});

describe('groupOpeningHours', () => {
  it('groups consecutive days with the same hours, Monday first', () => {
    const days = [
      closed(7),
      open(6, '10:00', '18:00'),
      open(3),
      open(1),
      open(2),
      open(5),
      open(4),
    ];

    expect(groupOpeningHours(days, 'en')).toEqual([
      { fromDay: 1, toDay: 5, hours: '10:00 – 19:00' },
      { fromDay: 6, toDay: 6, hours: '10:00 – 18:00' },
      { fromDay: 7, toDay: 7, hours: null },
    ]);
  });

  it('does not join days that are not next to each other', () => {
    expect(groupOpeningHours([open(1), closed(2), open(3)], 'en')).toEqual([
      { fromDay: 1, toDay: 1, hours: '10:00 – 19:00' },
      { fromDay: 2, toDay: 2, hours: null },
      { fromDay: 3, toDay: 3, hours: '10:00 – 19:00' },
    ]);
  });

  it('treats a day with a missing time as closed', () => {
    expect(groupOpeningHours([{ ...open(1), closeTime: null }], 'en')).toEqual([
      { fromDay: 1, toDay: 1, hours: null },
    ]);
  });

  it('returns no rows when there is no schedule', () => {
    expect(groupOpeningHours([], 'en')).toEqual([]);
  });
});
