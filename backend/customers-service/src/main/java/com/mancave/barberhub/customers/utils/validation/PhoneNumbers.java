package com.mancave.barberhub.billing.utils.validation;

import java.util.regex.Pattern;

/**
 * Phone numbers are stored in E.164 (+15145550123), the same rule as customers-service
 * ({@code Customer.normalizePhoneNumber}): "+..." is already international, and 10 digits without "+"
 * is a North American number.
 */
public final class PhoneNumbers {

    private static final Pattern ALLOWED_CHARACTERS = Pattern.compile("^\\+?[0-9 ().-]{7,20}$");
    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private PhoneNumbers() {
    }

    /** The number in E.164, or null if it is not a valid phone number (e.g. "----------" or letters). */
    public static String toE164(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (!ALLOWED_CHARACTERS.matcher(trimmed).matches()) {
            return null;
        }
        String digits = trimmed.replaceAll("\\D", "");
        String normalized = (!trimmed.startsWith("+") && digits.length() == 10) ? "+1" + digits : "+" + digits;
        return E164.matcher(normalized).matches() ? normalized : null;
    }
}
