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

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Customer aggregate root (Customer Management sub-domain).
 *
 * <p>The customer's email is not stored here: the login email in {@link UserAccount}
 * is the single source of truth for email (M2 DDD change).</p>
 */
@Entity
@Table(name = "customers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only, use register(...)
public class Customer {

    static final int MAX_NAME_LENGTH = 80;
    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    @Id
    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "first_name", nullable = false, length = MAX_NAME_LENGTH)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = MAX_NAME_LENGTH)
    private String lastName;

    /** Stored in E.164 format (e.g. +15146042040) so walk-in lookups by phone always match. */
    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    private String phoneNumber;

    // VARCHAR, not a native enum type, so schema validation passes on both H2 and PostgreSQL.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "preferred_language", nullable = false, length = 2)
    private LanguageEnum preferredLanguage;

    @Column(name = "registered_on", nullable = false, updatable = false)
    private LocalDate registeredOn;

    private Customer(String firstName, String lastName, String phoneNumber,
                     LanguageEnum preferredLanguage, LocalDate registeredOn) {
        this.customerId = UUID.randomUUID();
        this.firstName = requireName(firstName, "firstName");
        this.lastName = requireName(lastName, "lastName");
        this.phoneNumber = normalizePhoneNumber(phoneNumber);
        this.preferredLanguage = preferredLanguage != null ? preferredLanguage : LanguageEnum.DEFAULT;
        if (registeredOn == null) {
            throw new InvalidInputException("validation.registrationDate.required");
        }
        this.registeredOn = registeredOn;
    }

    /**
     * Creates a new customer profile and enforces the Customer invariants:
     * full name not blank, contact info (phone) provided, preferred language not null.
     */
    public static Customer register(String firstName, String lastName, String phoneNumber,
                                    LanguageEnum preferredLanguage, LocalDate registeredOn) {
        return new Customer(firstName, lastName, phoneNumber, preferredLanguage, registeredOn);
    }

    public void changePreferredLanguage(LanguageEnum language) {
        if (language == null) {
            throw new InvalidInputException("validation.preferredLanguage.required");
        }
        this.preferredLanguage = language;
    }

    /**
     * Puts a phone number in E.164 format. Use it before every lookup by phone
     * (for example {@link CustomerRepository#existsByPhoneNumber}) so "514-604-2040",
     * "(514) 604 2040" and "+1 514 604 2040" are all the same number.
     * Ten-digit numbers are treated as North American (+1).
     */
    public static String normalizePhoneNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException("validation.phoneNumber.required");
        }
        String trimmed = raw.trim();
        String digits = trimmed.replaceAll("\\D", "");

        // "+..." is already international; 10 digits without "+" is a North American number.
        String normalized = (!trimmed.startsWith("+") && digits.length() == 10)
                ? "+1" + digits
                : "+" + digits;

        if (!E164.matcher(normalized).matches()) {
            throw new InvalidInputException("validation.phoneNumber.invalid");
        }
        return normalized;
    }

    // field is "firstName" or "lastName": the message keys are validation.<field>.required / .size
    private static String requireName(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("validation." + field + ".required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidInputException("validation." + field + ".size");
        }
        return trimmed;
    }
}
