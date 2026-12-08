package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/v1/customers/signup (the "Create your account" form, MCBH-15).
 *
 * <p>The password is only passed on to Auth0, which stores it. It is never saved or logged
 * here, and {@link #toString()} hides it.</p>
 *
 * @param preferredLanguage EN or FR (the language the page was shown in); English when missing
 */
public record CustomerSignupRequestModel(
        @NotBlank(message = "{validation.firstName.required}")
        @Size(max = 80, message = "{validation.firstName.size}")
        String firstName,

        @NotBlank(message = "{validation.lastName.required}")
        @Size(max = 80, message = "{validation.lastName.size}")
        String lastName,

        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        @Size(max = 254, message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.phoneNumber.required}")
        @Pattern(regexp = PhoneNumberFormat.REGEX, message = "{validation.phoneNumber.invalid}")
        String phoneNumber,

        @NotBlank(message = "{validation.password.required}")
        @Size(min = 8, max = 128, message = "{validation.password.size}")
        String password,

        LanguageEnum preferredLanguage) {

    @Override
    public String toString() {
        return "CustomerSignupRequestModel[firstName=" + firstName + ", lastName=" + lastName
                + ", email=" + email + ", phoneNumber=" + phoneNumber + ", password=***"
                + ", preferredLanguage=" + preferredLanguage + "]";
    }
}
