package com.mancave.barberhub.customers.dataaccesslayer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserAccountRepositoryTest {

    private static final String AUTH0_ID = "auth0|6750a1b2c3d4e5f6a7b8c9d0";
    private static final String GOOGLE_ID = "google-oauth2|104857600123456789012";

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private Customer customer;

    @BeforeEach
    void setUp() {
        userAccountRepository.deleteAll();
        customerRepository.deleteAll();
        customer = customerRepository.saveAndFlush(
                Customer.register("Alex", "Tremblay", "514-604-2040", LanguageEnum.EN, LocalDate.of(2026, 12, 4)));
    }

    @Test
    void findByAuth0UserId_returnsTheAccountWithItsCustomerRoleAndProfile() {
        userAccountRepository.saveAndFlush(
                UserAccount.createCustomerAccount(AUTH0_ID, "Alex@Mail.com", customer.getCustomerId()));

        UserAccount found = userAccountRepository.findByAuth0UserId(AUTH0_ID).orElseThrow();

        assertThat(found.getEmail()).isEqualTo("alex@mail.com");
        assertThat(found.getRole()).isEqualTo(UserRoleEnum.CUSTOMER);
        assertThat(found.getLinkedProfileId()).isEqualTo(customer.getCustomerId());
        assertThat(found.isActive()).isTrue();
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void findByAuth0UserId_withUnknownId_returnsEmpty() {
        assertThat(userAccountRepository.findByAuth0UserId("auth0|unknown")).isEmpty();
    }

    @Test
    void existsByEmail_worksWithTheNormalizedEmail() {
        userAccountRepository.saveAndFlush(
                UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", customer.getCustomerId()));

        assertThat(userAccountRepository.existsByEmail(UserAccount.normalizeEmail(" ALEX@mail.com "))).isTrue();
        assertThat(userAccountRepository.existsByEmail("someone.else@mail.com")).isFalse();
    }

    // AC "If the email is already used": the same email through Google gives a different Auth0 user.
    @Test
    void save_withAnEmailAlreadyUsedByAnotherAuth0User_violatesTheUniqueConstraint() {
        userAccountRepository.saveAndFlush(
                UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", customer.getCustomerId()));

        UserAccount sameEmailThroughGoogle =
                UserAccount.createCustomerAccount(GOOGLE_ID, "Alex@mail.com", UUID.randomUUID());

        assertThatThrownBy(() -> userAccountRepository.saveAndFlush(sameEmailThroughGoogle))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_withAnAuth0IdAlreadyUsed_violatesTheUniqueConstraint() {
        userAccountRepository.saveAndFlush(
                UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", customer.getCustomerId()));

        UserAccount sameAuth0User =
                UserAccount.createCustomerAccount(AUTH0_ID, "other@mail.com", UUID.randomUUID());

        assertThatThrownBy(() -> userAccountRepository.saveAndFlush(sameAuth0User))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
