package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;

import java.time.Duration;
import java.time.Instant;

public record InvoiceDeliveryDTO(String invoiceNumber, String email, EmailStatus emailStatus) {

    static final Duration SENDING_LIMIT = Duration.ofMinutes(1);

    public static InvoiceDeliveryDTO from(Invoice invoice, Instant now) {
        return new InvoiceDeliveryDTO(invoice.getInvoiceNumber(), invoice.getCustomerEmail(),
                shownStatus(invoice, now));
    }

    static EmailStatus shownStatus(Invoice invoice, Instant now) {
        boolean interrupted = invoice.getEmailStatus() == EmailStatus.PENDING
                && invoice.getCreatedAt().plus(SENDING_LIMIT).isBefore(now);
        return interrupted ? EmailStatus.FAILED : invoice.getEmailStatus();
    }
}
