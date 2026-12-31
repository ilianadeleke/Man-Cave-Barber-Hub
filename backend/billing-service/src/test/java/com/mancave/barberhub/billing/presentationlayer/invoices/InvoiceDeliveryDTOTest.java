package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceDeliveryDTOTest {

    private static final Instant CREATED = Instant.parse("2026-12-27T15:00:00Z");

    @ParameterizedTest
    @CsvSource({
            "PENDING, 5, PENDING",
            "PENDING, 61, FAILED",
            "SENT, 61, SENT",
            "FAILED, 5, FAILED"})
    void anEmailStillPendingAfterAMinute_countsAsNotSent(EmailStatus saved, long secondsLater, EmailStatus shown) {
        Invoice invoice = Invoice.builder().invoiceNumber("INV-1000").emailStatus(saved).createdAt(CREATED).build();

        assertThat(InvoiceDeliveryDTO.from(invoice, CREATED.plusSeconds(secondsLater)).emailStatus())
                .isEqualTo(shown);
    }
}
