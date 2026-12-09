package com.mancave.barberhub.customers.dataaccesslayer;

import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CustomerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Test
    void register_withValidData_createsCustomerWithTrimmedNamesAndNormalizedPhone() {
        Customer customer = Customer.register("  Alex ", " Tremblay ", "(514) 604-2040", LanguageEnum.FR, TODAY);

        assertThat(customer.getCustomerId()).isNotNull();
        assertThat(customer.getFirstName()).isEqualTo("Alex");
        assertThat(customer.getLastName()).isEqualTo("Tremblay");
        assertThat(customer.getPhoneNumber()).isEqualTo("+15146042040");
        assertThat(customer.getPreferredLanguage()).isEqualTo(LanguageEnum.FR);
        assertThat(customer.getRegisteredOn()).isEqualTo(TODAY);
    }

    @Test
    void register_withoutLanguage_defaultsToEnglish() {
        Customer customer = Customer.register("Alex", "Tremblay", "5146042040", null, TODAY);

        assertThat(customer.getPreferredLanguage()).isEqualTo(LanguageEnum.EN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void register_withBlankFirstName_throws(String firstName) {
        assertThatThrownBy(() -> Customer.register(firstName, "Tremblay", "5146042040", LanguageEnum.EN, TODAY))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void register_withNameTooLong_throws() {
        String tooLong = "a".repeat(Customer.MAX_NAME_LENGTH + 1);

        assertThatThrownBy(() -> Customer.register("Alex", tooLong, "5146042040", LanguageEnum.EN, TODAY))
                .isInstanceOf(InvalidInputException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"514-604-2040", "(514) 604 2040", "+1 514 604 2040", "1-514-604-2040", "+15146042040"})
    void normalizePhoneNumber_givesTheSameValueForEveryFormat(String raw) {
        assertThat(Customer.normalizePhoneNumber(raw)).isEqualTo("+15146042040");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "12345", "abc", "+0123456789", "+1234567890123456"})
    void normalizePhoneNumber_withInvalidNumber_throws(String raw) {
        assertThatThrownBy(() -> Customer.normalizePhoneNumber(raw))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void changePreferredLanguage_toNull_throws() {
        Customer customer = Customer.register("Alex", "Tremblay", "5146042040", LanguageEnum.EN, TODAY);

        assertThatThrownBy(() -> customer.changePreferredLanguage(null))
                .isInstanceOf(InvalidInputException.class);
    }
}
