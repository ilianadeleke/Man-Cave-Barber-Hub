package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record InvoiceSummaryDTO(
        UUID invoiceId,
        String invoiceNumber,
        String customerName,
        String customerEmail,
        LocalDate appointmentDate,
        LocalTime startTime,
        String serviceName,
        String barberName,
        BigDecimal total,
        EmailStatus emailStatus) {

    public static InvoiceSummaryDTO from(Invoice invoice, Instant now) {
        return new InvoiceSummaryDTO(
                invoice.getInvoiceId(),
                invoice.getInvoiceNumber(),
                invoice.getCustomerName(),
                invoice.getCustomerEmail(),
                invoice.getAppointmentDate(),
                invoice.getStartTime(),
                invoice.getServiceName(),
                invoice.getBarberName(),
                invoice.getTotal(),
                InvoiceDeliveryDTO.shownStatus(invoice, now));
    }
}
