package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceDeliveryDTO;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceRequestDTO;
import com.mancave.barberhub.billing.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final InvoiceWriter writer;
    private final InvoiceSender sender;
    private final Clock clock;

    public InvoiceDeliveryDTO create(InvoiceRequestDTO request, Locale locale) {
        Optional<Invoice> existing = invoices.findByAppointmentId(request.appointmentId());
        if (existing.isPresent()) {
            return delivery(existing.get());
        }
        Invoice invoice;
        try {
            invoice = writer.save(request, "fr".equals(locale.getLanguage()) ? "fr" : "en");
        } catch (DataIntegrityViolationException ex) {
            return invoices.findByAppointmentId(request.appointmentId())
                    .map(this::delivery)
                    .orElseThrow(() -> ex);
        }
        log.info("Invoice {} created for appointment {}", invoice.getInvoiceNumber(), invoice.getAppointmentId());
        sender.send(invoice);
        return delivery(invoice);
    }

    public InvoiceDeliveryDTO findDelivery(String customerSub, UUID appointmentId) {
        return invoices.findByAppointmentIdAndCustomerSub(appointmentId, customerSub)
                .map(this::delivery)
                .orElseThrow(() -> new NotFoundException(InvoiceWriter.NOT_FOUND));
    }

    private InvoiceDeliveryDTO delivery(Invoice invoice) {
        return InvoiceDeliveryDTO.from(invoice, clock.instant());
    }
}
