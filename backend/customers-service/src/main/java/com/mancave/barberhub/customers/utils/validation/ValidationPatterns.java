package com.mancave.barberhub.customers.utils.validation;

/**
 * Formats checked the same way in the Angular forms (core/validation/app-validators.ts) and here,
 * so a request that skips the form gets the same answer (SEC-01).
 */
public final class ValidationPatterns {

    /** something@domain.tld; same as EMAIL_PATTERN in app-validators.ts. Use with {@code @Email(regexp = ...)}. */
    public static final String EMAIL = "^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    private ValidationPatterns() {
    }
}
