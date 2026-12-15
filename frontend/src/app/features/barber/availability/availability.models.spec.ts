import { HttpErrorResponse } from '@angular/common/http';
import {
  ShopDay,
  WorkingDay,
  dayProblem,
  errorMessage,
  minutes,
  normalizeDay,
  shopToday,
  timeOptions,
} from './availability.models';

const shop: ShopDay = { dayOfWeek: 6, openTime: '10:00:00', closeTime: '18:00:00', closed: false };

function day(changes: Partial<WorkingDay> = {}): WorkingDay {
  return {
    dayOfWeek: 6,
    working: true,
    startTime: '10:00',
    endTime: '18:00',
    breakStart: null,
    breakEnd: null,
    ...changes,
  };
}

describe('availability models', () => {
  it('reads times as minutes and rejects anything else', () => {
    expect(minutes('13:30')).toBe(810);
    expect(minutes('13:30:00')).toBe(810);
    expect(minutes(null)).toBeNaN();
    expect(minutes('25:00')).toBeNaN();
  });

  it('drops the seconds the API sends', () => {
    expect(
      normalizeDay(day({ startTime: '10:00:00', breakStart: '13:00:00', breakEnd: null })),
    ).toEqual(day({ startTime: '10:00', breakStart: '13:00', breakEnd: null }));
  });

  it('accepts a day off and hours inside the shop hours', () => {
    expect(dayProblem(day({ working: false, startTime: null }), undefined)).toBeNull();
    expect(dayProblem(day(), shop)).toBeNull();
    expect(dayProblem(day({ breakStart: '13:00', breakEnd: '13:30' }), shop)).toBeNull();
  });

  it('flags reversed, equal or missing hours', () => {
    for (const changes of [{ endTime: '09:00' }, { endTime: '10:00' }, { startTime: null }]) {
      expect(dayProblem(day(changes), shop)?.key).toBe('availability.errors.timeRange');
    }
  });

  it('flags a working day when the shop is closed', () => {
    expect(dayProblem(day(), { ...shop, closed: true })).toEqual({
      key: 'availability.errors.shopClosed',
      field: 'day',
    });
    expect(dayProblem(day(), undefined)?.key).toBe('availability.errors.shopClosed');
  });

  it('names the shop opening and closing time when hours fall outside them', () => {
    expect(dayProblem(day({ startTime: '09:30' }), shop)).toEqual({
      key: 'availability.errors.opensAt',
      params: { time: '10:00' },
      field: 'start',
    });
    expect(dayProblem(day({ endTime: '19:00' }), shop)).toEqual({
      key: 'availability.errors.closesAt',
      params: { time: '18:00' },
      field: 'end',
    });
  });

  it('flags a break that is incomplete, reversed or outside the working hours', () => {
    for (const changes of [
      { breakStart: '13:00', breakEnd: null },
      { breakStart: null, breakEnd: '13:00' },
      { breakStart: '14:00', breakEnd: '13:00' },
      { breakStart: '09:00', breakEnd: '10:30' },
      { breakStart: '17:30', breakEnd: '18:30' },
    ]) {
      expect(dayProblem(day(changes), shop)?.field).toBe('break');
    }
  });

  it('shows the API message for client errors and a fallback otherwise', () => {
    const badRequest = new HttpErrorResponse({ status: 400, error: { message: 'Too late.' } });
    const serverError = new HttpErrorResponse({ status: 500, error: { message: 'Boom' } });
    const noMessage = new HttpErrorResponse({ status: 404, error: null });

    expect(errorMessage(badRequest, 'fallback')).toEqual({ text: 'Too late.' });
    expect(errorMessage(serverError, 'fallback')).toEqual({ key: 'fallback' });
    expect(errorMessage(noMessage, 'fallback')).toEqual({ key: 'fallback' });
    expect(errorMessage(new Error('x'), 'fallback')).toEqual({ key: 'fallback' });
  });

  it('offers every quarter hour and keeps an off-grid saved time', () => {
    expect(timeOptions(null)).toHaveLength(96);
    expect(timeOptions('10:00')).toHaveLength(96);
    expect(timeOptions(null)[1]).toBe('00:15');
    const withOdd = timeOptions('10:10');
    expect(withOdd).toHaveLength(97);
    expect(withOdd.indexOf('10:10')).toBe(withOdd.indexOf('10:00') + 1);
  });

  it('gives today in the shop time zone as yyyy-mm-dd', () => {
    expect(shopToday()).toMatch(/^\d{4}-\d{2}-\d{2}$/);
  });
});
