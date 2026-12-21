import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

// Shared form rules (SEC-01).
// Each rule has the same twin on the backend, so a request that skips the form is refused with the same message (see docs/cross-cutting/form-validation.md):

export const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).*$/;
export const EMAIL_PATTERN = /^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$/;

const PHONE_CHARACTERS = /^\+?[0-9 ().-]{7,20}$/;
const E164 = /^\+[1-9]\d{7,14}$/;

export const PRICE_MAX = 999_999.99;
const ISO_DATE = /^(\d{4})-(\d{2})-(\d{2})$/;

function isEmpty(value: unknown): boolean {
  return value === null || value === undefined || value === '';
}

//The phone number in E.164 (+15145550123), or null. Same rule as PhoneNumbers.toE164 in billing-service.
export function toE164(raw: string): string | null {
  const trimmed = raw.trim();
  if (!PHONE_CHARACTERS.test(trimmed)) return null;
  const digits = trimmed.replace(/\D/g, '');
  const normalized =
    !trimmed.startsWith('+') && digits.length === 10 ? `+1${digits}` : `+${digits}`;
  return E164.test(normalized) ? normalized : null;
}

// Today as yyyy-mm-dd in the user's time zone (what <input type="date"> gives).
export function todayIso(now: Date = new Date()): string {
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

function isRealDate(value: string): boolean {
  const match = ISO_DATE.exec(value);
  if (!match) return false;
  const [year, month, day] = [Number(match[1]), Number(match[2]), Number(match[3])];
  const date = new Date(Date.UTC(year, month - 1, day));
  return (
    date.getUTCFullYear() === year && date.getUTCMonth() === month - 1 && date.getUTCDate() === day
  );
}

export interface DateRules {
  // Refuse a date before today (bookings, reward start dates).
  notPast?: boolean;
  // Refuse a date after today (dates of a past visit, report periods).
  notFuture?: boolean;
}

export class AppValidators {
  //Required, and not only spaces. Use it instead of Validators.required for text; "   " passes Validators.required but the backend's @NotBlank refuses it.
  static notBlank(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (isEmpty(value)) return { required: true };
    if (typeof value === 'string' && value.trim() === '') return { required: true };
    if (Array.isArray(value) && value.length === 0) return { required: true };
    return null;
  }

  // An email with a domain and an extension (Angular's Validators.email accepts "a@b").
  static email(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (isEmpty(value)) return null;
    return EMAIL_PATTERN.test(String(value).trim()) ? null : { email: true };
  }

  static password(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (isEmpty(value)) return null;
    return PASSWORD_PATTERN.test(String(value)) ? null : { password: true };
  }

  // A phone number the backend can save in E.164: refuses "----------" or letters.
  static phone(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (isEmpty(value)) return null;
    return toE164(String(value)) ? null : { phone: true };
  }

  // A price in dollars: greater than 0, at most 2 decimals, at most 999,999.99.
  static price(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (isEmpty(value)) return null;
    const text = String(value).trim();
    const amount = Number(text);
    if (text === '' || !Number.isFinite(amount)) return { price: true };
    if (amount <= 0) return { positive: true };
    if (!/^\d+(\.\d{1,2})?$/.test(text)) return { priceDecimals: true };
    if (amount > PRICE_MAX) return { max: { max: PRICE_MAX, actual: amount } };
    return null;
  }

  // A real calendar date as yyyy-mm-dd (refuses 2026-02-30), optionally not in the past or future.
  static date(rules: DateRules = {}): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (isEmpty(value)) return null;
      const text = String(value);
      if (!isRealDate(text)) return { date: true };
      const today = todayIso();

      // yyyy-mm-dd strings compare in date order.
      if (rules.notPast && text < today) return { datePast: true };
      if (rules.notFuture && text > today) return { dateFuture: true };
      return null;
    };
  }
}
