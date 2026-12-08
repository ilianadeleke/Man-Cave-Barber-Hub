package com.mancave.barberhub.customers.dataaccesslayer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Use the H2 database from src/test/resources/application.yml (PostgreSQL mode) and run
// the real Flyway migration, instead of letting Spring create its own empty database.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CustomerRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void setUp() {
        customerRepository.deleteAll();
    }

    @Test
    void save_thenFindById_returnsTheSameCustomer() {
        Customer saved = customerRepository.saveAndFlush(
                Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.FR, TODAY));

        Customer found = customerRepository.findById(saved.getCustomerId()).orElseThrow();

        assertThat(found.getFirstName()).isEqualTo("Alex");
        assertThat(found.getLastName()).isEqualTo("Tremblay");
        assertThat(found.getPhoneNumber()).isEqualTo("+15146042040");
        assertThat(found.getPreferredLanguage()).isEqualTo(LanguageEnum.FR);
        assertThat(found.getRegisteredOn()).isEqualTo(TODAY);
    }

    @Test
    void existsByPhoneNumber_matchesOnlyTheNormalizedNumber() {
        customerRepository.saveAndFlush(
                Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, TODAY));

        assertThat(customerRepository.existsByPhoneNumber(Customer.normalizePhoneNumber("(514) 604 2040"))).isTrue();
        assertThat(customerRepository.existsByPhoneNumber(Customer.normalizePhoneNumber("438-555-0000"))).isFalse();
    }

    @Test
    void findByPhoneNumber_returnsTheCustomer() {
        Customer saved = customerRepository.saveAndFlush(
                Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, TODAY));

        assertThat(customerRepository.findByPhoneNumber("+15146042040"))
                .get()
                .extracting(Customer::getCustomerId)
                .isEqualTo(saved.getCustomerId());
    }

    @Test
    void save_withAPhoneNumberAlreadyUsed_violatesTheUniqueConstraint() {
        customerRepository.saveAndFlush(
                Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, TODAY));

        Customer sameNumber = Customer.register("Sam", "Roy", "+1 514 604 2040", LanguageEnum.EN, TODAY);

        assertThatThrownBy(() -> customerRepository.saveAndFlush(sameNumber))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
