package com.mancave.barberhub.billing.utils.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumbersTest {

    @Test
    void savesANorthAmericanNumberWithPlusOne() {
        assertThat(PhoneNumbers.toE164("514-555-0123")).isEqualTo("+15145550123");
        assertThat(PhoneNumbers.toE164(" (514) 555 0123 ")).isEqualTo("+15145550123");
    }

    @Test
    void keepsAnInternationalNumber() {
        assertThat(PhoneNumbers.toE164("+1 514 555 0123")).isEqualTo("+15145550123");
        assertThat(PhoneNumbers.toE164("+33 1 23 45 67 89")).isEqualTo("+33123456789");
    }

    @ParameterizedTest
    @ValueSource(strings = {"----------", "abc-def-ghij", "+0123456789", "+1234567890123456789", "12345", ""})
    void refusesWhatIsNotAPhoneNumber(String raw) {
        assertThat(PhoneNumbers.toE164(raw)).isNull();
    }

    @Test
    void neverReturnsMoreThan16Characters() {
        // The column is VARCHAR(16): "+" and at most 15 digits.
        assertThat(PhoneNumbers.toE164("+123 456 789 012 345")).hasSizeLessThanOrEqualTo(16);
    }
}
