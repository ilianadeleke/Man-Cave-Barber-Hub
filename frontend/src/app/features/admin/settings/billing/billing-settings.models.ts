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
  barberPercentage: number;
  shopPercentage: number;
  invoicePrefix: string;
  invoiceNote: string | null;
  updatedAt: string;
}

/** The shop's share is not sent: the backend sets it to 100 minus the barber's share. */
export type ShopBillingSettingsRequest = Omit<ShopBillingSettings, 'shopPercentage' | 'updatedAt'>;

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
export const BILLING_PHONE_PATTERN = /^\+?[0-9 ().-]{10,20}$/;
export const INVOICE_PREFIX_PATTERN = /^[A-Za-z0-9-]{1,10}$/;

/** Values for a shop that has never saved its billing information (Quebec rates). */
export const DEFAULT_BILLING_VALUES = {
  province: 'QC',
  gstRate: 5,
  qstRate: 9.975,
  invoicePrefix: 'INV',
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
