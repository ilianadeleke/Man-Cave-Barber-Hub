package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.domainclientlayer.ResendClient;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceDeliveryDTO;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceRequestDTO;
import com.mancave.barberhub.billing.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final InvoiceWriter writer;
    private final InvoicePdf pdf;
    private final InvoiceEmail email;
    private final ResendClient resend;

    public InvoiceDeliveryDTO create(InvoiceRequestDTO request, Locale locale) {
        Optional<Invoice> existing = invoices.findByAppointmentId(request.appointmentId());
        if (existing.isPresent()) {
            return InvoiceDeliveryDTO.from(existing.get());
        }
        Invoice invoice;
        try {
            invoice = writer.save(request, "fr".equals(locale.getLanguage()) ? "fr" : "en");
        } catch (DataIntegrityViolationException ex) {
            return invoices.findByAppointmentId(request.appointmentId())
                    .map(InvoiceDeliveryDTO::from)
                    .orElseThrow(() -> ex);
        }
        log.info("Invoice {} created for appointment {}", invoice.getInvoiceNumber(), invoice.getAppointmentId());
        return InvoiceDeliveryDTO.from(writer.recordDelivery(invoice.getInvoiceId(), deliver(invoice)));
    }

    public InvoiceDeliveryDTO findDelivery(String customerSub, UUID appointmentId) {
        return invoices.findByAppointmentIdAndCustomerSub(appointmentId, customerSub)
                .map(InvoiceDeliveryDTO::from)
                .orElseThrow(() -> new NotFoundException(InvoiceWriter.NOT_FOUND));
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
