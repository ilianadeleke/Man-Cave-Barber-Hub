package com.mancave.barberhub.customers.presentationlayer;

/**
 * Loose phone format accepted from forms: digits, spaces, (), dots, dashes and an optional
 * leading +. The exact number is checked and normalized by Customer.normalizePhoneNumber.
 * The frontend uses the same pattern (PHONE_PATTERN in account.models.ts).
 */
final class PhoneNumberFormat {

    static final String REGEX = "^\\+?[0-9 ().-]{7,20}$";

    private PhoneNumberFormat() {
    }
}
