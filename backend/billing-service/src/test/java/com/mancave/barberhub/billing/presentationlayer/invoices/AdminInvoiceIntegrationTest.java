package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.businesslayer.invoices.EmailMessage;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailNotSentException;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.domainclientlayer.ResendClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminInvoiceIntegrationTest {

    private static final String URL = "/api/v1/invoices";
    private static final Instant BOOKED = Instant.parse("2026-12-20T15:00:00Z");

    @Autowired private MockMvc mvc;
    @Autowired private InvoiceRepository invoices;
    @MockBean private ResendClient resend;

    @AfterEach
    void cleanUp() {
        invoices.deleteAll();
    }

    private Invoice save(int number, String customer, String date, EmailStatus status) {
        return save(number, customer, date, status, BOOKED.plusSeconds(number));
    }

    private Invoice save(int number, String customer, String date, EmailStatus status, Instant createdAt) {
        return invoices.save(Invoice.builder()
                .invoiceId(UUID.randomUUID()).invoiceNumber("INV-" + number).appointmentId(UUID.randomUUID())
                .customerSub("auth0|customer").customerName(customer).customerEmail("old@example.com").language("en")
                .appointmentDate(LocalDate.parse(date)).startTime(LocalTime.of(10, 30)).durationMinutes(30)
                .barberName("Emiliano").serviceName("Classic Haircut")
                .price(new BigDecimal("30.00")).gstRate(new BigDecimal("5")).qstRate(new BigDecimal("9.975"))
                .gstAmount(new BigDecimal("1.50")).qstAmount(new BigDecimal("2.99")).total(new BigDecimal("34.49"))
                .shopName("Man Cave").shopEmail("shop@example.com").shopPhone("+15146042040")
                .shopAddress("3678 Ch. de Chambly, Longueuil, QC J4L 1N8")
                .emailStatus(status).createdAt(createdAt).build());
    }

    private ResultActions resend(UUID invoiceId, String email) throws Exception {
        return mvc.perform(post(URL + "/" + invoiceId + "/resend").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\"}".formatted(email)));
    }

    private Invoice reload(Invoice invoice) {
        return invoices.findById(invoice.getInvoiceId()).orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({
            "MARTIN, , INV-2001",
            "inv-2002, , INV-2002",
            "' 2003 ', , INV-2003",
            "'', 2027-01-06, INV-2002",
            "lea, 2027-01-06, INV-2002"})
    void search_findsByNameNumberOrDate(String text, String date, String expected) throws Exception {
        save(2001, "Alex Martin", "2027-01-05", EmailStatus.SENT);
        save(2002, "Lea Roy", "2027-01-06", EmailStatus.FAILED);
        save(2003, null, "2027-01-07", EmailStatus.SENT);

        mvc.perform(get(URL).param("search", text).param("date", date == null ? "" : date))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoices[*].invoiceNumber", contains(expected)))
                .andExpect(jsonPath("$.more").value(false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "!", "nobody"})
    void search_treatsWildcardsAsText(String text) throws Exception {
        save(2001, "Alex Martin", "2027-01-05", EmailStatus.SENT);

        mvc.perform(get(URL).param("search", text)).andExpect(jsonPath("$.invoices", hasSize(0)));
    }

    @Test
    void search_withoutFilters_showsTheNewestFirstAndSaysWhenThereAreMore() throws Exception {
        for (int number = 3001; number <= 3051; number++) {
            save(number, "Alex Martin", "2027-01-05", EmailStatus.SENT);
        }

        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.invoices", hasSize(50)))
                .andExpect(jsonPath("$.invoices[0].invoiceNumber").value("INV-3051"))
                .andExpect(jsonPath("$.more").value(true));
    }

    @Test
    void search_refusesAnInvalidDate() throws Exception {
        mvc.perform(get(URL).param("date", "tomorrow")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void resend_emailsTheSavedInvoiceAndMarksItSent() throws Exception {
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", EmailStatus.FAILED);

        resend(invoice.getInvoiceId(), "old@example.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceNumber").value("INV-2001"))
                .andExpect(jsonPath("$.emailStatus").value("SENT"));

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(resend).send(message.capture());
        assertThat(message.getValue().to()).isEqualTo("old@example.com");
        assertThat(message.getValue().attachmentName()).isEqualTo("INV-2001.pdf");
        assertThat(reload(invoice).getEmailSentAt()).isNotNull();
    }

    @Test
    void resend_toAnotherAddress_keepsThatAddress() throws Exception {
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", EmailStatus.SENT);

        resend(invoice.getInvoiceId(), "new@example.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.customerEmail").value("new@example.com"));

        assertThat(reload(invoice).getCustomerEmail()).isEqualTo("new@example.com");
    }

    @Test
    void resendingTwice_usesADifferentIdempotencyKeyEachTime() throws Exception {
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", EmailStatus.SENT);

        resend(invoice.getInvoiceId(), "old@example.com").andExpect(status().isOk());
        resend(invoice.getInvoiceId(), "old@example.com").andExpect(status().isOk());

        ArgumentCaptor<EmailMessage> messages = ArgumentCaptor.forClass(EmailMessage.class);
        verify(resend, times(2)).send(messages.capture());
        assertThat(messages.getAllValues()).extracting(EmailMessage::idempotencyKey)
                .doesNotHaveDuplicates()
                .doesNotContain("invoice-" + invoice.getInvoiceId());
    }

    @ParameterizedTest
    @CsvSource({"SENT, SENT", "FAILED, FAILED", "PENDING, FAILED"})
    void whenTheResendFails_theAddressAndAnEarlierSuccessAreKept(EmailStatus before, EmailStatus after)
            throws Exception {
        doThrow(new EmailNotSentException("Resend answered 403")).when(resend).send(any());
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", before);

        resend(invoice.getInvoiceId(), "new@example.com").andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message")
                        .value("The invoice couldn't be sent. Check the email address and try again."));

        assertThat(reload(invoice).getEmailStatus()).isEqualTo(after);
        assertThat(reload(invoice).getCustomerEmail()).isEqualTo("old@example.com");
    }

    @Test
    void resend_waitsForTheFirstEmailToFinish() throws Exception {
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", EmailStatus.PENDING, Instant.now());

        resend(invoice.getInvoiceId(), "old@example.com").andExpect(status().isConflict());

        verify(resend, never()).send(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "alex", "alex@example"})
    void resend_refusesAnInvalidEmail(String email) throws Exception {
        Invoice invoice = save(2001, "Alex Martin", "2027-01-05", EmailStatus.FAILED);

        resend(invoice.getInvoiceId(), email).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty());

        verify(resend, never()).send(any());
    }

    @Test
    void resend_ofAnUnknownInvoice_isNotFound() throws Exception {
        resend(UUID.randomUUID(), "old@example.com").andExpect(status().isNotFound());
    }
}
