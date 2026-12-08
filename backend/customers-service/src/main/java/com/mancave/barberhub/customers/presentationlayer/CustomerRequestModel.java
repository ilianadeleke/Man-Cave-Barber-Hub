package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/v1/customers/me ("Complete your profile" after signing up with Google).
 *
 * <p>Email and role are deliberately not here: the email comes from the Auth0 token and the
 * role is always CUSTOMER, so a client can never choose them.</p>
 *
 * @param preferredLanguage EN or FR; English is used when it is missing
 */
public record CustomerRequestModel(
        @NotBlank(message = "{validation.firstName.required}")
        @Size(max = 80, message = "{validation.firstName.size}")
        String firstName,

        @NotBlank(message = "{validation.lastName.required}")
        @Size(max = 80, message = "{validation.lastName.size}")
        String lastName,

        @NotBlank(message = "{validation.phoneNumber.required}")
        @Pattern(regexp = PhoneNumberFormat.REGEX, message = "{validation.phoneNumber.invalid}")
        String phoneNumber,

        LanguageEnum preferredLanguage) {
}
