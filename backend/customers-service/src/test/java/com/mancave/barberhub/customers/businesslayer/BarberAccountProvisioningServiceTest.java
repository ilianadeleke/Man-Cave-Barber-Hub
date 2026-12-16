package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import com.mancave.barberhub.customers.domainclientlayer.Auth0ManagementClient;
import com.mancave.barberhub.customers.domainclientlayer.Auth0NewUser;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ExternalServiceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.UUID;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BarberAccountProvisioningServiceTest {
    @Mock UserAccountRepository repository;
    @Mock BarberAccountWriter writer;
    @Mock Auth0ManagementClient auth0;
    private final UUID barberId = UUID.randomUUID();
    private final String email = "alex@example.com";
    private final String auth0Id = "auth0|barber";

    private BarberAccountProvisioningService service() {
        return new BarberAccountProvisioningService(repository, writer, auth0, "rol_test", "spa_test");
    }

    private BarberAccountProvisioningService.Result provision() {
        return service().provision(barberId, "Alex@Example.com", "Alex", "Martin", LanguageEnum.EN);
    }

    @Test void resolvesOnlyActiveBarberAccountsByAuth0Id() {
        UserAccount barber = UserAccount.createBarberAccount(auth0Id, email, barberId);
        when(repository.findByAuth0UserId(auth0Id)).thenReturn(Optional.of(barber));
        assertThat(service().findLinkedBarberId(auth0Id)).contains(barberId);
        barber.deactivate();
        assertThat(service().findLinkedBarberId(auth0Id)).isEmpty();
        when(repository.findByAuth0UserId(auth0Id)).thenReturn(Optional.of(
                UserAccount.createCustomerAccount(auth0Id, email, barberId)));
        assertThat(service().findLinkedBarberId(auth0Id)).isEmpty();
        when(repository.findByAuth0UserId(auth0Id)).thenReturn(Optional.empty());
        assertThat(service().findLinkedBarberId(auth0Id)).isEmpty();
        verifyNoInteractions(auth0, writer);
    }

    @Test void createsRoleThenPersistsThenRequestsInvitation() {
        UserAccount account = UserAccount.createBarberAccount(auth0Id, email, barberId);
        when(auth0.createUser(any(Auth0NewUser.class), eq(false))).thenReturn(auth0Id);
        when(writer.save(auth0Id, email, barberId)).thenReturn(account);
        var result = provision();
        assertThat(result.accountId()).isEqualTo(account.getUserId());
        assertThat(result.invitationRequested()).isTrue();
        var ordered = inOrder(repository, auth0, writer);
        ordered.verify(repository).existsByEmail(email);
        ordered.verify(auth0).createUser(argThat(user -> user.email().equals(email) && user.password().length() >= 40), eq(false));
        ordered.verify(auth0).assignRole(auth0Id, "rol_test");
        ordered.verify(writer).save(auth0Id, email, barberId);
        ordered.verify(auth0).sendPasswordSetupEmail(email, "spa_test");
        verify(auth0, never()).deleteUser(anyString());
    }

    @Test void rejectsDuplicateBeforeContactingAuth0() {
        when(repository.existsByEmail(email)).thenReturn(true);
        assertThatThrownBy(this::provision).isInstanceOf(ConflictException.class);
        verifyNoInteractions(auth0, writer);
    }

    @Test void deletesNewAuth0AccountIfRoleAssignmentFails() {
        when(auth0.createUser(any(Auth0NewUser.class), eq(false))).thenReturn(auth0Id);
        doThrow(new ExternalServiceException("unavailable")).when(auth0).assignRole(auth0Id, "rol_test");
        assertThatThrownBy(this::provision).isInstanceOf(ExternalServiceException.class);
        verify(auth0).deleteUser(auth0Id);
        verifyNoInteractions(writer);
        verify(auth0, never()).sendPasswordSetupEmail(anyString(), anyString());
    }

    @Test void deletesNewAuth0AccountIfPersistenceFails() {
        when(auth0.createUser(any(Auth0NewUser.class), eq(false))).thenReturn(auth0Id);
        when(writer.save(auth0Id, email, barberId)).thenThrow(new IllegalStateException("database failure"));
        assertThatThrownBy(this::provision).isInstanceOf(IllegalStateException.class);
        verify(auth0).deleteUser(auth0Id);
        verify(auth0, never()).sendPasswordSetupEmail(anyString(), anyString());
    }

    @Test void reportsInvitationFailureWithoutDeletingPersistedAccount() {
        UserAccount account = UserAccount.createBarberAccount(auth0Id, email, barberId);
        when(auth0.createUser(any(Auth0NewUser.class), eq(false))).thenReturn(auth0Id);
        when(writer.save(auth0Id, email, barberId)).thenReturn(account);
        doThrow(new ExternalServiceException("unavailable")).when(auth0).sendPasswordSetupEmail(email, "spa_test");
        var result = provision();
        assertThat(result.accountId()).isEqualTo(account.getUserId());
        assertThat(result.invitationRequested()).isFalse();
        verify(auth0, never()).deleteUser(anyString());
    }
}
