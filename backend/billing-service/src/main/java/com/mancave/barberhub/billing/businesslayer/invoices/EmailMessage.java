package com.mancave.barberhub.billing.businesslayer.invoices;

public record EmailMessage(
        String idempotencyKey,
        String fromName,
        String replyTo,
        String to,
        String subject,
        String html,
        String text,
        String attachmentName,
        byte[] attachment) {
}
