import { FormControl } from '@angular/forms';
import { AppValidators, todayIso, toE164 } from './app-validators';

function errorsOf(validator: (c: FormControl) => unknown, value: unknown) {
  return validator(new FormControl(value));
}

describe('AppValidators', () => {
  it('notBlank refuses empty values and values made only of spaces', () => {
    for (const value of [null, undefined, '', '   ', '\n\t', []]) {
      expect(errorsOf(AppValidators.notBlank, value)).toEqual({ required: true });
    }
    expect(errorsOf(AppValidators.notBlank, ' Alex ')).toBeNull();
    expect(errorsOf(AppValidators.notBlank, 0)).toBeNull();
  });

  it('email needs a domain with an extension', () => {
    for (const value of ['alex.martin@email.com', "o'brien+cuts@mail.example.ca", 'A@B.CO']) {
      expect(errorsOf(AppValidators.email, value)).toBeNull();
    }
    for (const value of ['alex', 'alex@email', '@email.com', 'alex@@email.com', 'a b@email.com']) {
      expect(errorsOf(AppValidators.email, value)).toEqual({ email: true });
    }
    expect(errorsOf(AppValidators.email, '')).toBeNull();
  });

  it('password needs a lower-case letter, a capital letter and a number, like Auth0 Fair', () => {
    for (const value of ['S3cure-pass!', 'Aa9aaaaa', 'abcDEF12']) {
      expect(errorsOf(AppValidators.password, value)).toBeNull();
    }
    for (const value of ['alllower1', 'ALLUPPER1', 'NoNumbers', '12345678']) {
      expect(errorsOf(AppValidators.password, value)).toEqual({ password: true });
    }
    expect(errorsOf(AppValidators.password, '')).toBeNull();
  });

  it('phone accepts the usual ways to write a number and refuses the rest', () => {
    for (const value of ['514-555-0123', '(514) 555-0123', '+1 514 555 0123', '5145550123']) {
      expect(errorsOf(AppValidators.phone, value)).toBeNull();
    }
    for (const value of ['----------', '514-555', 'call me', '+0 514 555 0123']) {
      expect(errorsOf(AppValidators.phone, value)).toEqual({ phone: true });
    }
  });

  it('puts phone numbers in E.164 like the backend', () => {
    expect(toE164('(514) 555-0123')).toBe('+15145550123');
    expect(toE164('+33 1 23 45 67 89')).toBe('+33123456789');
    expect(toE164('abc')).toBeNull();
  });

  it('price is greater than 0, with at most 2 decimals and below a million', () => {
    expect(errorsOf(AppValidators.price, 25)).toBeNull();
    expect(errorsOf(AppValidators.price, '25.50')).toBeNull();
    expect(errorsOf(AppValidators.price, 0)).toEqual({ positive: true });
    expect(errorsOf(AppValidators.price, -5)).toEqual({ positive: true });
    expect(errorsOf(AppValidators.price, 12.345)).toEqual({ priceDecimals: true });
    expect(errorsOf(AppValidators.price, 'abc')).toEqual({ price: true });
    expect(errorsOf(AppValidators.price, 1_000_000)).toEqual({
      max: { max: 999_999.99, actual: 1_000_000 },
    });
    expect(errorsOf(AppValidators.price, null)).toBeNull();
  });

  it('date refuses dates that do not exist', () => {
    const date = AppValidators.date();
    expect(errorsOf(date, '2026-12-10')).toBeNull();
    expect(errorsOf(date, '2028-02-29')).toBeNull();
    for (const value of ['2026-02-30', '2026-13-01', '10/12/2026', 'tomorrow']) {
      expect(errorsOf(date, value)).toEqual({ date: true });
    }
  });

  it('date can refuse the past or the future', () => {
    const today = todayIso();
    expect(errorsOf(AppValidators.date({ notPast: true }), today)).toBeNull();
    expect(errorsOf(AppValidators.date({ notPast: true }), '2000-01-01')).toEqual({
      datePast: true,
    });
    expect(errorsOf(AppValidators.date({ notFuture: true }), today)).toBeNull();
    expect(errorsOf(AppValidators.date({ notFuture: true }), '2999-01-01')).toEqual({
      dateFuture: true,
    });
  });

  it('gives today in the local time zone as yyyy-mm-dd', () => {
    expect(todayIso(new Date(2026, 0, 5, 23, 30))).toBe('2026-01-05');
  });
});
