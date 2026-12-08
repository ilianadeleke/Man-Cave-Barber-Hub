package com.mancave.barberhub.customers.dataaccesslayer;

import com.mancave.barberhub.customers.utils.exceptions.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * UserAccount aggregate root (Identity &amp; Access sub-domain).
 *
 * <p>Login and passwords are handled by Auth0, so no password is stored here.
 * The account is linked to Auth0 by {@code auth0UserId} (the token's "sub" claim)
 * and to its business profile by {@code linkedProfileId}.</p>
 */
@Entity
@Table(name = "user_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only, use the factory methods
public class UserAccount {

    static final int MAX_EMAIL_LENGTH = 254;
    static final int MAX_AUTH0_ID_LENGTH = 128;

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "auth0_user_id", nullable = false, unique = true, updatable = false,
            length = MAX_AUTH0_ID_LENGTH)
    private String auth0UserId;

    /** Always lower-case, see {@link #normalizeEmail(String)}. */
    @Column(name = "email", nullable = false, unique = true, length = MAX_EMAIL_LENGTH)
    private String email;

    // VARCHAR, not a native enum type, so schema validation passes on both H2 and PostgreSQL.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "role", nullable = false, length = 10)
    private UserRoleEnum role;

    /** customerId for a CUSTOMER, barberId for a BARBER, null for an ADMIN. */
    @Column(name = "linked_profile_id")
    private UUID linkedProfileId;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private UserAccount(String auth0UserId, String email, UserRoleEnum role, UUID linkedProfileId) {
        if (auth0UserId == null || auth0UserId.isBlank()) {
            throw new InvalidInputException("validation.auth0UserId.required");
        }
        if (auth0UserId.length() > MAX_AUTH0_ID_LENGTH) {
            throw new InvalidInputException("validation.auth0UserId.size");
        }
        if (role == null) {
            throw new InvalidInputException("validation.role.required");
        }
        if (role != UserRoleEnum.ADMIN && linkedProfileId == null) {
            throw new InvalidInputException("validation.account.profileRequired");
        }
        this.userId = UUID.randomUUID();
        this.auth0UserId = auth0UserId;
        this.email = normalizeEmail(email);
        this.role = role;
        this.linkedProfileId = linkedProfileId;
        this.active = true;
        this.createdAt = Instant.now();
    }

    /**
     * Creates the account of a customer who just signed up (MCBH-15).
     * The role is always CUSTOMER: it never comes from the request.
     */
    public static UserAccount createCustomerAccount(String auth0UserId, String email, UUID customerId) {
        return new UserAccount(auth0UserId, email, UserRoleEnum.CUSTOMER, customerId);
    }

    /**
     * Trims and lower-cases an email. Use it before every lookup by email
     * (for example {@link UserAccountRepository#existsByEmail}) so "Alex@Mail.com"
     * and "alex@mail.com" are treated as the same address.
     */
    public static String normalizeEmail(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException("validation.email.required");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_EMAIL_LENGTH || !normalized.contains("@")) {
            throw new InvalidInputException("validation.email.invalid");
        }
        return normalized;
    }

    public void deactivate() {
        this.active = false;
    }
}
