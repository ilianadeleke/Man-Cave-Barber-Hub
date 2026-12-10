
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record EmployeeFormDTO(

        @NotBlank
        @Size(max = 100)
        String firstName,

        @NotBlank
        @Size(max = 100)
        String lastName,

        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotBlank
        @Size(max = 30)
        String phoneNumber,

        @NotBlank
        String role,

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 2)
        BigDecimal barberPercentage,

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 2)
        BigDecimal shopPercentage,

        @NotNull
        BarberStatusEnum barberStatus,

        @Size(max = 2000)
        String bio,

        @Size(max = 2048)
        String profilePhotoUrl,

        @NotEmpty
        Set<@NotNull UUID> serviceIds

) {
}
