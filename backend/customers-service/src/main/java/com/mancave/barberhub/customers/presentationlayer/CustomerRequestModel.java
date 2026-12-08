package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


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
