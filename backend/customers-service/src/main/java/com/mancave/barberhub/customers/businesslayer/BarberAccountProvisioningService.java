package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import com.mancave.barberhub.customers.dataaccesslayer.UserRoleEnum;
import com.mancave.barberhub.customers.domainclientlayer.Auth0ManagementClient;
import com.mancave.barberhub.customers.domainclientlayer.Auth0NewUser;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ExternalServiceException;
import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/** Account-side provisioning only. A secured cross-service caller must supply an existing barber ID. */
@Slf4j
@Service
public class BarberAccountProvisioningService {
    private final UserAccountRepository repository;
    private final BarberAccountWriter writer;
    private final Auth0ManagementClient auth0;
    private final String barberRoleId;
    private final String spaClientId;
    private final SecureRandom random = new SecureRandom();

    public BarberAccountProvisioningService(UserAccountRepository repository, BarberAccountWriter writer,
            Auth0ManagementClient auth0, @Value("${AUTH0_BARBER_ROLE_ID:}") String barberRoleId,
            @Value("${AUTH0_SPA_CLIENT_ID:}") String spaClientId) {
        this.repository = repository;
        this.writer = writer;
        this.auth0 = auth0;
        this.barberRoleId = barberRoleId;
        this.spaClientId = spaClientId;
    }

    // Deliberately not @Transactional: external calls run outside the writer's short transaction.
    public Result provision(UUID barberId, String email, String firstName, String lastName, LanguageEnum language) {
        if (barberId == null || firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new InvalidInputException("validation.account.profileRequired");
        }
        String normalized = UserAccount.normalizeEmail(email);
        if (repository.existsByEmail(normalized)) {
            throw new ConflictException("error.customer.emailTaken", "email");
        }
        if (barberRoleId.isBlank() || spaClientId.isBlank()) {
            throw new ExternalServiceException("error.auth0.unavailable");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String temporaryPassword = "Aa9!" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String auth0Id = auth0.createUser(new Auth0NewUser(normalized, temporaryPassword,
                firstName.trim(), lastName.trim(), language == null ? LanguageEnum.DEFAULT : language), false);
        UserAccount account;
        try {
            auth0.assignRole(auth0Id, barberRoleId);
            account = writer.save(auth0Id, normalized, barberId);
        } catch (RuntimeException failure) {
            auth0.deleteUser(auth0Id);
            throw failure;
        }
        try {
            auth0.sendPasswordSetupEmail(normalized, spaClientId);
            return new Result(account.getUserId(), true);
        } catch (ExternalServiceException failure) {
            // Account is already persisted; don't delete it or create a second account on retry.
            log.warn("Password-setup email request failed for barber account {}", account.getUserId());
            return new Result(account.getUserId(), false);
        }
    }

    public Optional<UUID> findLinkedBarberId(String auth0UserId) {
        return repository.findByAuth0UserId(auth0UserId)
                .filter(account -> account.isActive() && account.getRole() == UserRoleEnum.BARBER)
                .map(UserAccount::getLinkedProfileId);
    }

    public record Result(UUID accountId, boolean invitationRequested) { }
}
