package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.utils.sanitization.RawInput;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record InvoiceRequestDTO(
        @NotNull UUID appointmentId,
        @RawInput @NotBlank @Size(max = 128) @Pattern(regexp = "[^\\p{Cntrl}\\s]+") String customerSub,
        @Size(max = 201) String customerName,
        @Email @Size(max = 254) String customerEmail,
        @NotNull LocalDate date,
        @NotNull LocalTime startTime,
        @Positive int durationMinutes,
        @NotBlank @Size(max = 101) String barberName,
        @NotBlank @Size(max = 100) String serviceName,
        @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal price) {
}
