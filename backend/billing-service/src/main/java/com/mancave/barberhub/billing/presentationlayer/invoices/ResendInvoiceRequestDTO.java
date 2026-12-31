package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.utils.validation.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResendInvoiceRequestDTO(
        @NotBlank(message = "{validation.billing.required}")
        @Email(regexp = ValidationPatterns.EMAIL, message = "{validation.billing.email.invalid}")
        @Size(max = 254, message = "{validation.billing.tooLong}")
        String email) {
}
