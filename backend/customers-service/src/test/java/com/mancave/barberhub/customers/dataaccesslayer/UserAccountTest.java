package com.mancave.barberhub.customers.dataaccesslayer;

import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountTest {

    private static final String AUTH0_ID = "auth0|6750a1b2c3d4e5f6a7b8c9d0";

    @Test
    void createCustomerAccount_alwaysHasCustomerRoleAndIsActive() {
        UUID customerId = UUID.randomUUID();

        UserAccount account = UserAccount.createCustomerAccount(AUTH0_ID, "  Alex@Mail.COM ", customerId);

        assertThat(account.getUserId()).isNotNull();
        assertThat(account.getAuth0UserId()).isEqualTo(AUTH0_ID);
        assertThat(account.getEmail()).isEqualTo("alex@mail.com");
        assertThat(account.getRole()).isEqualTo(UserRoleEnum.CUSTOMER);
        assertThat(account.getLinkedProfileId()).isEqualTo(customerId);
        assertThat(account.isActive()).isTrue();
        assertThat(account.getCreatedAt()).isNotNull();
    }

    @Test
    void createBarberAccount_linksProfileAndSetsRole() {
        UUID barberId = UUID.randomUUID();
        UserAccount account = UserAccount.createBarberAccount(AUTH0_ID, "  Alex@Mail.COM ", barberId);
        assertThat(account.getRole()).isEqualTo(UserRoleEnum.BARBER);
        assertThat(account.getLinkedProfileId()).isEqualTo(barberId);
        assertThat(account.getEmail()).isEqualTo("alex@mail.com");
        assertThat(account.isActive()).isTrue();
    }

    @Test
    void createBarberAccount_withoutProfile_throws() {
        assertThatThrownBy(() -> UserAccount.createBarberAccount(AUTH0_ID, "alex@mail.com", null))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void createCustomerAccount_withoutProfile_throws() {
        assertThatThrownBy(() -> UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", null))
                .isInstanceOf(InvalidInputException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void createCustomerAccount_withoutAuth0Id_throws(String auth0Id) {
        assertThatThrownBy(() -> UserAccount.createCustomerAccount(auth0Id, "alex@mail.com", UUID.randomUUID()))
                .isInstanceOf(InvalidInputException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "not-an-email"})
    void normalizeEmail_withInvalidEmail_throws(String email) {
        assertThatThrownBy(() -> UserAccount.normalizeEmail(email))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void deactivate_setsActiveToFalse() {
        UserAccount account = UserAccount.createCustomerAccount(AUTH0_ID, "alex@mail.com", UUID.randomUUID());

        account.deactivate();

        assertThat(account.isActive()).isFalse();
    }
}
