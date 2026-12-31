package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceSearchDTO;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceSummaryDTO;
import com.mancave.barberhub.billing.utils.exceptions.ConflictException;
import com.mancave.barberhub.billing.utils.exceptions.NotFoundException;
import com.mancave.barberhub.billing.utils.sanitization.InputSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceResendService {

    static final int MAX_RESULTS = 50;
    static final String UNKNOWN = "error.invoices.unknown";
    static final String STILL_SENDING = "error.invoices.stillSending";

    private final InvoiceRepository invoices;
    private final InvoiceWriter writer;
    private final InvoiceSender sender;
    private final Clock clock;

    public InvoiceSearchDTO search(String text, LocalDate date) {
        List<Invoice> found = invoices.findBy(InvoiceSearch.matching(InputSanitizer.clean(text), date),
                query -> query.sortBy(Sort.by(Sort.Direction.DESC, "createdAt", "invoiceNumber"))
                        .limit(MAX_RESULTS + 1)
                        .all());
        Instant now = clock.instant();
        return new InvoiceSearchDTO(
                found.stream().limit(MAX_RESULTS).map(invoice -> InvoiceSummaryDTO.from(invoice, now)).toList(),
                found.size() > MAX_RESULTS);
    }

    public InvoiceSummaryDTO resend(UUID invoiceId, String recipient) {
        Invoice invoice = invoices.findById(invoiceId).orElseThrow(() -> new NotFoundException(UNKNOWN));
        if (summary(invoice).emailStatus() == EmailStatus.PENDING) {
            throw new ConflictException(STILL_SENDING);
        }
        try {
            sender.resend(invoice, recipient);
        } catch (EmailNotSentException ex) {
            writer.recordFailedResend(invoiceId);
            throw ex;
        }
        return summary(writer.recordResend(invoiceId, recipient));
    }

    private InvoiceSummaryDTO summary(Invoice invoice) {
        return InvoiceSummaryDTO.from(invoice, clock.instant());
    }
}
