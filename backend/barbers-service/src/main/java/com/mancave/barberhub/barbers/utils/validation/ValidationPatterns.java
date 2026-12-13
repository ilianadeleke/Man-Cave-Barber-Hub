package com.mancave.barberhub.barbers.utils.validation;

/**
 * Formats checked the same way in the Angular forms (core/validation/app-validators.ts) and here,
 * so a request that skips the form gets the same answer (SEC-01).
 */
public final class ValidationPatterns {

    /** something@domain.tld; same as EMAIL_PATTERN in app-validators.ts. Use with {@code @Email(regexp = ...)}. */
    public static final String EMAIL = "^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    /** Characters a phone number may be typed with: 514-555-0123, (514) 555-0123, +1 514 555 0123. */
    public static final String PHONE = "^\\+?[0-9 ().-]{7,20}$";

    /** A secure web address (https://), safe to show as a link or an image: no javascript: or data: URL. */
    public static final String HTTPS_URL = "^https://[^\\s<>\"]+$";

    private ValidationPatterns() {
    }
}
