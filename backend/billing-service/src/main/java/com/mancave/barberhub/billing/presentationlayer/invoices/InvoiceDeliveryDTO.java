package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;

public record InvoiceDeliveryDTO(String invoiceNumber, String email, boolean emailSent) {

    public static InvoiceDeliveryDTO from(Invoice invoice) {
        return new InvoiceDeliveryDTO(invoice.getInvoiceNumber(), invoice.getCustomerEmail(),
                invoice.getEmailStatus() == EmailStatus.SENT);
    }
}
