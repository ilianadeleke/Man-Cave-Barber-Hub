package com.mancave.barberhub.billing.presentationlayer.invoices;

import java.util.List;

public record InvoiceSearchDTO(List<InvoiceSummaryDTO> invoices, boolean more) {
}
