import { AbstractControl, ValidationErrors } from '@angular/forms';

export const SERVICE_CATEGORIES = [
  'HAIRCUT',
  'BEARD',
  'SHAVE',
  'COLOUR',
  'KIDS',
  'PACKAGE',
  'OTHER',
] as const;

export type ServiceCategory = (typeof SERVICE_CATEGORIES)[number];

export const CATEGORY_LABELS: Record<ServiceCategory, string> = {
  HAIRCUT: 'admin.services.categories.haircut',
  BEARD: 'admin.services.categories.beard',
  SHAVE: 'admin.services.categories.shave',
  COLOUR: 'admin.services.categories.colour',
  KIDS: 'admin.services.categories.kids',
  PACKAGE: 'admin.services.categories.package',
  OTHER: 'admin.services.categories.other',
};

export interface BarberService {
  serviceId: string;
  name: string;
  description: string;
  category: ServiceCategory;
  durationMinutes: number;
  price: number;
  active: boolean;
  /** Short label on the customer card, e.g. "Popular". */
  badge?: string | null;
  /** True when the price is a starting price ("from $60"). */
  priceFrom?: boolean;
}

export interface ServiceRequest {
  name: string;
  description: string;
  category: ServiceCategory;
  durationMinutes: number;
  price: number;
  active: boolean;
  badge: string | null;
  priceFrom: boolean;
}

export const SERVICE_NAME_MAX_LENGTH = 80;
export const SERVICE_BADGE_MAX_LENGTH = 20;
export const SERVICE_DESCRIPTION_MAX_LENGTH = 255;

function isEmpty(value: unknown): boolean {
  return value === null || value === undefined || value === '';
}

export function positive(control: AbstractControl): ValidationErrors | null {
  if (isEmpty(control.value)) return null;
  return Number(control.value) > 0 ? null : { positive: true };
}

export function wholeNumber(control: AbstractControl): ValidationErrors | null {
  if (isEmpty(control.value)) return null;
  return Number.isInteger(Number(control.value)) ? null : { wholeNumber: true };
}
