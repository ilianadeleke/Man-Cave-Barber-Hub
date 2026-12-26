import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** GET/PUT /api/v1/invoices/settings (billing-service, MCBH-58). */
export interface ShopBillingSettings {
  businessName: string;
  email: string;
  phone: string;
  street: string;
  city: string;
  province: string;
  postalCode: string;
  gstNumber: string;
  qstNumber: string;
  gstRate: number;
  qstRate: number;
  invoicePrefix: string;
  invoiceNote: string | null;
  updatedAt: string;
}

export type ShopBillingSettingsRequest = Omit<ShopBillingSettings, 'updatedAt'>;

type CompletedLater = 'email' | 'gstNumber' | 'qstNumber';

export type StoredBillingSettings = Omit<ShopBillingSettings, CompletedLater> &
  Record<CompletedLater, string | null>;

export function isComplete(settings: StoredBillingSettings): settings is ShopBillingSettings {
  return !!settings.email && !!settings.gstNumber && !!settings.qstNumber;
}

export const PROVINCES = [
  'AB',
  'BC',
  'MB',
  'NB',
  'NL',
  'NS',
  'NT',
  'NU',
  'ON',
  'PE',
  'QC',
  'SK',
  'YT',
] as const;

// Same rules as ShopBillingSettingsRequestDTO in billing-service.
/** GST/HST account: 9-digit business number + RT + 4 digits, e.g. 123456789RT0001. */
export const GST_NUMBER_PATTERN = /^\s*\d{9}\s*RT\s*\d{4}\s*$/i;
/** QST file: 10 digits + TQ + 4 digits, e.g. 1234567890TQ0001. */
export const QST_NUMBER_PATTERN = /^\s*\d{10}\s*TQ\s*\d{4}\s*$/i;
export const POSTAL_CODE_PATTERN = /^[A-Za-z]\d[A-Za-z][ -]?\d[A-Za-z]\d$/;
export const INVOICE_PREFIX_PATTERN = /^[A-Za-z0-9-]{1,10}$/;

/** Values for a shop that has never saved its billing information (Quebec rates). */
export const DEFAULT_BILLING_VALUES = {
  province: 'QC',
  gstRate: 5,
  qstRate: 9.975,
  invoicePrefix: 'INV-',
};

/** Refuses numbers with more than `max` decimals (e.g. 9.9751 when max is 3). */
export function maxDecimals(max: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;
    if (value === null || value === undefined || value === '') return null;
    const [, decimals = ''] = String(value).split('.');
    return decimals.length > max ? { decimals: { max } } : null;
  };
}

const PHONE_CHARACTERS = /^\+?[0-9 ().-]{7,20}$/;
const E164 = /^\+[1-9]\d{7,14}$/;

/**
 * The number in E.164 (+15145550123), or null if it isn't a phone number. Same rule as the backend
 * (PhoneNumbers.toE164) and customers-service: 10 digits without "+" is a North American number.
 */
export function toE164(raw: string): string | null {
  const trimmed = raw.trim();
  if (!PHONE_CHARACTERS.test(trimmed)) return null;
  const digits = trimmed.replace(/\D/g, '');
  const normalized =
    !trimmed.startsWith('+') && digits.length === 10 ? `+1${digits}` : `+${digits}`;
  return E164.test(normalized) ? normalized : null;
}

/** Refuses phone numbers that toE164 can't read, such as "----------". Empty is left to `required`. */
export function phoneNumber(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;
    if (!value) return null;
    return toE164(String(value)) ? null : { phone: true };
  };
}

/** "+15145550123" -> "514-555-0123" for North American numbers; other numbers stay as they are. */
export function formatPhone(e164: string): string {
  const match = /^\+1(\d{3})(\d{3})(\d{4})$/.exec(e164);
  return match ? `${match[1]}-${match[2]}-${match[3]}` : e164;
}
