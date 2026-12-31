package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.domainclientlayer.ResendClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceSender {

    private final InvoiceWriter writer;
    private final InvoicePdf pdf;
    private final InvoiceEmail email;
    private final ResendClient resend;

    @Async
    public void send(Invoice invoice) {
        writer.recordDelivery(invoice.getInvoiceId(), deliver(invoice));
    }

    private boolean deliver(Invoice invoice) {
        if (invoice.getCustomerEmail() == null) {
            log.warn("Invoice {} not emailed: the customer has no email address", invoice.getInvoiceNumber());
            return false;
        }
        try {
            resend.send(email.compose(invoice, pdf.render(invoice)));
            log.info("Invoice {} emailed", invoice.getInvoiceNumber());
            return true;
        } catch (RuntimeException ex) {
            log.error("Invoice {} not emailed: {}", invoice.getInvoiceNumber(), reason(ex));
            return false;
        }
    }

    private static String reason(RuntimeException ex) {
        return ex instanceof EmailNotSentException ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
