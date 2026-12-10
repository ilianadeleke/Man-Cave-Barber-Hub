import { FormControl } from '@angular/forms';
import { formatPhone, phoneNumber, toE164 } from './billing-settings.models';

describe('phone numbers', () => {
  it('saves North American numbers with +1, like the backend', () => {
    expect(toE164('514-555-0123')).toBe('+15145550123');
    expect(toE164(' (514) 555 0123 ')).toBe('+15145550123');
    expect(toE164('+33 1 23 45 67 89')).toBe('+33123456789');
  });

  it('refuses what is not a phone number', () => {
    for (const raw of [
      '----------',
      'abc-def-ghij',
      '+0123456789',
      '+1234567890123456789',
      '12345',
    ]) {
      expect(toE164(raw)).toBeNull();
    }
  });

  it('is a form validator that leaves empty values to required', () => {
    expect(phoneNumber()(new FormControl(''))).toBeNull();
    expect(phoneNumber()(new FormControl('514-555-0123'))).toBeNull();
    expect(phoneNumber()(new FormControl('----------'))).toEqual({ phone: true });
  });

  it('shows North American numbers the usual way', () => {
    expect(formatPhone('+15145550123')).toBe('514-555-0123');
    expect(formatPhone('+33123456789')).toBe('+33123456789');
  });
});
