package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.utils.validation.ValidPhoneNumber;
import com.mancave.barberhub.barbers.utils.validation.ValidationPatterns;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** The employee form. The Angular form checks the same rules; messages: validation.* in messages.properties. */
public record EmployeeFormDTO(

        @NotBlank(message = "{validation.required}")
        @Size(max = 100, message = "{validation.tooLong}")
        String firstName,

        @NotBlank(message = "{validation.required}")
        @Size(max = 100, message = "{validation.tooLong}")
        String lastName,

        @NotBlank(message = "{validation.required}")
        @Email(regexp = ValidationPatterns.EMAIL, message = "{validation.email.invalid}")
        @Size(max = 254, message = "{validation.tooLong}")
        String email,

        @NotBlank(message = "{validation.required}")
        @ValidPhoneNumber(message = "{validation.phone.invalid}")
        String phoneNumber,

        @NotBlank(message = "{validation.required}")
        String role,

        @NotNull(message = "{validation.required}")
        @DecimalMin(value = "0.0", message = "{validation.percentage.invalid}")
        @DecimalMax(value = "100.0", message = "{validation.percentage.invalid}")
        @Digits(integer = 3, fraction = 2, message = "{validation.percentage.invalid}")
        BigDecimal barberPercentage,

        @NotNull(message = "{validation.required}")
        @DecimalMin(value = "0.0", message = "{validation.percentage.invalid}")
        @DecimalMax(value = "100.0", message = "{validation.percentage.invalid}")
        @Digits(integer = 3, fraction = 2, message = "{validation.percentage.invalid}")
        BigDecimal shopPercentage,

        @NotNull(message = "{validation.required}")
        BarberStatusEnum barberStatus,

        @Size(max = 2000, message = "{validation.tooLong}")
        String bio,

        @Size(max = 2048, message = "{validation.tooLong}")
        @Pattern(regexp = ValidationPatterns.HTTPS_URL, message = "{validation.url.invalid}")
        String profilePhotoUrl,

        @NotEmpty(message = "{validation.services.required}")
        Set<@NotNull UUID> serviceIds

) {
}
