package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.utils.sanitization.RawInput;
import com.mancave.barberhub.customers.utils.validation.ValidPhoneNumber;
import com.mancave.barberhub.customers.utils.validation.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record CustomerSignupRequestModel(
        @NotBlank(message = "{validation.firstName.required}")
        @Size(max = 80, message = "{validation.firstName.size}")
        String firstName,

        @NotBlank(message = "{validation.lastName.required}")
        @Size(max = 80, message = "{validation.lastName.size}")
        String lastName,

        @NotBlank(message = "{validation.email.required}")
        @Email(regexp = ValidationPatterns.EMAIL, message = "{validation.email.invalid}")
        @Size(max = 254, message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.phoneNumber.required}")
        @ValidPhoneNumber(message = "{validation.phoneNumber.invalid}")
        String phoneNumber,

        // Sent to Auth0 exactly as typed: not cleaned like the other fields (see InputSanitizer).
        @RawInput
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
