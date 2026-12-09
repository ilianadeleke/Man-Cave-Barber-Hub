package com.mancave.barberhub.billing.presentationlayer.settings;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * What the admin enters on Settings > Billing > Invoices.
 * Only the barber's share is sent: the shop's share is always 100 minus it.
 * The frontend checks the same rules (billing-settings.models.ts) so the messages match.
 */
public record ShopBillingSettingsRequestDTO(

        @NotBlank @Size(max = 100)
        String businessName,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank
        @Pattern(regexp = "^\\+?[0-9 ().-]{10,20}$", message = "Enter a valid phone number.")
        String phone,

        @NotBlank @Size(max = 150)
        String street,

        @NotBlank @Size(max = 80)
        String city,

        @NotBlank
        @Pattern(regexp = "^(AB|BC|MB|NB|NL|NS|NT|NU|ON|PE|QC|SK|YT)$",
                flags = Pattern.Flag.CASE_INSENSITIVE, message = "Choose a Canadian province or territory.")
        String province,

        @NotBlank
        @Pattern(regexp = "^[A-Za-z]\\d[A-Za-z][ -]?\\d[A-Za-z]\\d$", message = "Enter a valid postal code, for example H2X 1Y4.")
        String postalCode,

        // GST/HST account: 9-digit business number + RT + 4 digits.
        @NotBlank
        @Pattern(regexp = "^\\s*\\d{9}\\s*RT\\s*\\d{4}\\s*$", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Enter a GST number like 123456789RT0001.")
        String gstNumber,

        // QST file: 10 digits + TQ + 4 digits.
        @NotBlank
        @Pattern(regexp = "^\\s*\\d{10}\\s*TQ\\s*\\d{4}\\s*$", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Enter a QST number like 1234567890TQ0001.")
        String qstNumber,

        @NotNull
        @DecimalMin(value = "0", message = "Enter a rate between 0 and 100.")
        @DecimalMax(value = "100", message = "Enter a rate between 0 and 100.")
        @Digits(integer = 3, fraction = 3, message = "Use at most 3 decimals.")
        BigDecimal gstRate,

        @NotNull
        @DecimalMin(value = "0", message = "Enter a rate between 0 and 100.")
        @DecimalMax(value = "100", message = "Enter a rate between 0 and 100.")
        @Digits(integer = 3, fraction = 3, message = "Use at most 3 decimals.")
        BigDecimal qstRate,

        @NotNull
        @DecimalMin(value = "0", message = "Enter a percentage between 0 and 100.")
        @DecimalMax(value = "100", message = "Enter a percentage between 0 and 100.")
        @Digits(integer = 3, fraction = 2, message = "Use at most 2 decimals.")
        BigDecimal barberPercentage,

        @NotBlank
        @Pattern(regexp = "^[A-Za-z0-9-]{1,10}$", message = "Use up to 10 letters, digits or dashes.")
        String invoicePrefix,

        @Size(max = 500)
        String invoiceNote
) {
}
