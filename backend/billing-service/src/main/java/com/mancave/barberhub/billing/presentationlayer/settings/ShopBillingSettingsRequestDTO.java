package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.utils.validation.ValidPhoneNumber;
<<<<<<< HEAD
import com.mancave.barberhub.billing.utils.validation.ValidationPatterns;
=======
>>>>>>> b379da8e5bad62a0ed3134a4acaa095e4db085d7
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
 * The frontend checks the same rules (billing-settings.models.ts). Messages: validation.billing.* in messages.properties.
 */
public record ShopBillingSettingsRequestDTO(

        @NotBlank(message = "{validation.billing.required}")
        @Size(max = 100, message = "{validation.billing.tooLong}")
        String businessName,

        @NotBlank(message = "{validation.billing.required}")
<<<<<<< HEAD
        @Email(regexp = ValidationPatterns.EMAIL, message = "{validation.billing.email.invalid}")
=======
        @Email(message = "{validation.billing.email.invalid}")
>>>>>>> b379da8e5bad62a0ed3134a4acaa095e4db085d7
        @Size(max = 254, message = "{validation.billing.tooLong}")
        String email,

        // Saved in E.164 (+15145550123), like customers-service.
        @NotBlank(message = "{validation.billing.required}")
        @ValidPhoneNumber
        String phone,

        @NotBlank(message = "{validation.billing.required}")
        @Size(max = 150, message = "{validation.billing.tooLong}")
        String street,

        @NotBlank(message = "{validation.billing.required}")
        @Size(max = 80, message = "{validation.billing.tooLong}")
        String city,

        @NotBlank(message = "{validation.billing.required}")
        @Pattern(regexp = "^(AB|BC|MB|NB|NL|NS|NT|NU|ON|PE|QC|SK|YT)$",
                flags = Pattern.Flag.CASE_INSENSITIVE, message = "{validation.billing.province.invalid}")
        String province,

        @NotBlank(message = "{validation.billing.required}")
        @Pattern(regexp = "^[A-Za-z]\\d[A-Za-z][ -]?\\d[A-Za-z]\\d$", message = "{validation.billing.postalCode.invalid}")
        String postalCode,

        // GST/HST account: 9-digit business number + RT + 4 digits.
        @NotBlank(message = "{validation.billing.required}")
        @Pattern(regexp = "^\\s*\\d{9}\\s*RT\\s*\\d{4}\\s*$", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "{validation.billing.gstNumber.invalid}")
        String gstNumber,

        // QST file: 10 digits + TQ + 4 digits.
        @NotBlank(message = "{validation.billing.required}")
        @Pattern(regexp = "^\\s*\\d{10}\\s*TQ\\s*\\d{4}\\s*$", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "{validation.billing.qstNumber.invalid}")
        String qstNumber,

        @NotNull(message = "{validation.billing.required}")
        @DecimalMin(value = "0", message = "{validation.billing.rate.invalid}")
        @DecimalMax(value = "100", message = "{validation.billing.rate.invalid}")
        @Digits(integer = 3, fraction = 3, message = "{validation.billing.rate.invalid}")
        BigDecimal gstRate,

        @NotNull(message = "{validation.billing.required}")
        @DecimalMin(value = "0", message = "{validation.billing.rate.invalid}")
        @DecimalMax(value = "100", message = "{validation.billing.rate.invalid}")
        @Digits(integer = 3, fraction = 3, message = "{validation.billing.rate.invalid}")
        BigDecimal qstRate,

        @NotBlank(message = "{validation.billing.required}")
        @Pattern(regexp = "^[A-Za-z0-9-]{1,10}$", message = "{validation.billing.invoicePrefix.invalid}")
        String invoicePrefix,

        @Size(max = 500, message = "{validation.billing.tooLong}")
        String invoiceNote
) {
}
