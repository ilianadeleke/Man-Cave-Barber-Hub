package com.mancave.barberhub.billing.businesslayer.invoices;

import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.presentationlayer.invoices.InvoiceSummaryDTO;
import com.mancave.barberhub.billing.utils.exceptions.ConflictException;
import com.mancave.barberhub.billing.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceResendServiceTest {

    private static final UUID ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-28T15:00:00Z");

    @Mock private InvoiceRepository invoices;
    @Mock private InvoiceWriter writer;
    @Mock private InvoiceSender sender;
    private InvoiceResendService service;

    @BeforeEach
    void setUp() {
        service = new InvoiceResendService(invoices, writer, sender, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Invoice invoice(EmailStatus status, long secondsOld) {
        return Invoice.builder().invoiceId(ID).invoiceNumber("INV-1000").customerEmail("old@example.com")
                .emailStatus(status).createdAt(NOW.minusSeconds(secondsOld)).build();
    }

    @Test
    void resend_sendsTheEmailBeforeSavingTheResult() {
        Invoice failed = invoice(EmailStatus.FAILED, 500);
        when(invoices.findById(ID)).thenReturn(Optional.of(failed));
        when(writer.recordResend(ID, "new@example.com")).thenReturn(invoice(EmailStatus.SENT, 500));

        InvoiceSummaryDTO result = service.resend(ID, "new@example.com");

        InOrder order = inOrder(sender, writer);
        order.verify(sender).resend(failed, "new@example.com");
        order.verify(writer).recordResend(ID, "new@example.com");
        assertThat(result.emailStatus()).isEqualTo(EmailStatus.SENT);
    }

    @Test
    void resend_whenTheEmailFails_recordsItAndPassesTheErrorOn() {
        Invoice failed = invoice(EmailStatus.FAILED, 500);
        when(invoices.findById(ID)).thenReturn(Optional.of(failed));
        doThrow(new EmailNotSentException("Resend answered 403")).when(sender).resend(failed, "new@example.com");

        assertThatThrownBy(() -> service.resend(ID, "new@example.com")).isInstanceOf(EmailNotSentException.class);

        verify(writer).recordFailedResend(ID);
        verify(writer, never()).recordResend(any(), any());
    }

    @Test
    void resend_whileTheFirstEmailIsBeingSent_isRefused() {
        when(invoices.findById(ID)).thenReturn(Optional.of(invoice(EmailStatus.PENDING, 10)));

        assertThatThrownBy(() -> service.resend(ID, "old@example.com"))
                .isInstanceOf(ConflictException.class).hasMessage(InvoiceResendService.STILL_SENDING);

        verifyNoInteractions(sender, writer);
    }

    @Test
    void resend_ofAnInterruptedFirstEmail_isAllowed() {
        Invoice interrupted = invoice(EmailStatus.PENDING, 61);
        when(invoices.findById(ID)).thenReturn(Optional.of(interrupted));
        when(writer.recordResend(ID, "old@example.com")).thenReturn(invoice(EmailStatus.SENT, 61));

        service.resend(ID, "old@example.com");

        verify(sender).resend(interrupted, "old@example.com");
    }

    @Test
    void resend_ofAnUnknownInvoice_isNotFound() {
        when(invoices.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resend(ID, "old@example.com"))
                .isInstanceOf(NotFoundException.class).hasMessage(InvoiceResendService.UNKNOWN);
    }
}
