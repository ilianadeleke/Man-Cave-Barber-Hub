import { Language } from '../i18n/language.service';

export type ApiLanguage = 'EN' | 'FR';

export interface CustomerProfile {
  customerId: string;
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  preferredLanguage: ApiLanguage;
  registeredOn: string;
  emailVerified: boolean;
}

export interface SignupRequest {
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  password: string;
  preferredLanguage: ApiLanguage;
}

export interface ProfileRequest {
  firstName: string;
  lastName: string;
  phoneNumber: string;
  preferredLanguage: ApiLanguage;
}

export const PHONE_PATTERN = /^\+?[0-9 ().-]{7,20}$/;

export const NAME_MAX_LENGTH = 80;
export const PASSWORD_MIN_LENGTH = 8;
export const PASSWORD_MAX_LENGTH = 128;

export function toApiLanguage(language: Language): ApiLanguage {
  return language === 'fr' ? 'FR' : 'EN';
}
