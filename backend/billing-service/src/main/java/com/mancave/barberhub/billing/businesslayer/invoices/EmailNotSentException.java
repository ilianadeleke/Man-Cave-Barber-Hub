package com.mancave.barberhub.billing.businesslayer.invoices;

public class EmailNotSentException extends RuntimeException {
    public EmailNotSentException(String reason) {
        super(reason);
    }
}
