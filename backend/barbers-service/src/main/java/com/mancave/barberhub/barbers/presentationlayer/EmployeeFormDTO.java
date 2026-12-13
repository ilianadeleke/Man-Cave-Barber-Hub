<<<<<<< HEAD
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.utils.validation.ValidationPatterns;
=======

package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
>>>>>>> b379da8e5bad62a0ed3134a4acaa095e4db085d7
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

<<<<<<< HEAD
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
        @Pattern(regexp = ValidationPatterns.PHONE, message = "{validation.phone.invalid}")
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
=======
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
>>>>>>> b379da8e5bad62a0ed3134a4acaa095e4db085d7
        Set<@NotNull UUID> serviceIds

) {
}
