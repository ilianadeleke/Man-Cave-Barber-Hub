
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record EmployeeFormDTO(

        @NotBlank(message = "First name is required")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Phone number is required")
        @Size(max = 30)
        String phoneNumber,

        @NotBlank(message = "Role is required")
        String role,

        @NotNull(message = "Barber percentage is required")
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 2)
        BigDecimal barberPercentage,

        @NotNull(message = "Shop percentage is required")
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 2)
        BigDecimal shopPercentage,

        @NotNull(message = "Status is required")
        BarberStatusEnum barberStatus,

        @Size(max = 2000)
        String bio,

        @Size(max = 2048)
        String profilePhotoUrl,

        @NotEmpty(message = "Select at least one service")
        Set<@NotNull UUID> serviceIds

) {
}
