package com.mancave.barberhub.customers.dataaccesslayer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Pass emails through {@link UserAccount#normalizeEmail(String)} before calling these methods.
 */
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    /** Finds the account of the logged-in user from the token's "sub" claim. */
    Optional<UserAccount> findByAuth0UserId(String auth0UserId);

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmail(String email);
}
