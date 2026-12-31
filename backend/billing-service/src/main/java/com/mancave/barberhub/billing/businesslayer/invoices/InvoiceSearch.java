package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class InvoiceSearch {

    private static final char ESCAPE = '!';

    private InvoiceSearch() {
    }

    static Specification<Invoice> matching(String text, LocalDate appointmentDate) {
        return (invoice, query, builder) -> {
            List<Predicate> rules = new ArrayList<>();
            if (!text.isBlank()) {
                String pattern = "%" + text.toLowerCase(Locale.ROOT).replaceAll("[!%_]", ESCAPE + "$0") + "%";
                rules.add(builder.or(
                        builder.like(builder.lower(invoice.get("customerName")), pattern, ESCAPE),
                        builder.like(builder.lower(invoice.get("invoiceNumber")), pattern, ESCAPE)));
            }
            if (appointmentDate != null) {
                rules.add(builder.equal(invoice.get("appointmentDate"), appointmentDate));
            }
            return builder.and(rules.toArray(Predicate[]::new));
        };
    }
}
