package com.mancave.barberhub.billing.presentationlayer.invoices;

import com.mancave.barberhub.billing.businesslayer.invoices.EmailMessage;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailNotSentException;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.EmailStatus;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.Invoice;
import com.mancave.barberhub.billing.dataaccesslayer.invoices.InvoiceRepository;
import com.mancave.barberhub.billing.domainclientlayer.ResendClient;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "SHOP02_INTERNAL_KEY=secret")
@AutoConfigureMockMvc
class InvoiceIntegrationTest {

    private static final String DELIVERY = "/api/v1/invoices/appointments/";

    @Autowired private MockMvc mvc;
    @Autowired private InvoiceRepository invoices;
    @MockBean private ResendClient resend;

    @AfterEach
    void cleanUp() {
        await(() -> invoices.findAll().stream().noneMatch(i -> i.getEmailStatus() == EmailStatus.PENDING));
        invoices.deleteAll();
    }

    private Invoice finished(UUID appointmentId) {
        await(() -> invoices.findByAppointmentId(appointmentId).orElseThrow().getEmailStatus() != EmailStatus.PENDING);
        return invoices.findByAppointmentId(appointmentId).orElseThrow();
    }

    private static void await(Callable<Boolean> condition) {
        Awaitility.await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(20)).until(condition);
    }

    private static String body(UUID appointmentId, String email) {
        return """
                {"appointmentId": "%s", "customerSub": "auth0|customer", "customerName": "Alex Martin",
                 "customerEmail": %s, "date": "2099-01-05", "startTime": "10:30:00", "durationMinutes": 30,
                 "barberName": "Emiliano", "serviceName": "Classic Haircut", "price": 30.00}
                """.formatted(appointmentId, email == null ? "null" : "\"" + email + "\"");
    }

    private ResultActions create(UUID appointmentId, String email, String language) throws Exception {
        return mvc.perform(post("/internal/invoices").header("X-Shop02-Key", "secret")
                .header("Accept-Language", language)
                .contentType(MediaType.APPLICATION_JSON).content(body(appointmentId, email)));
    }

    @Test
    void create_savesTheInvoiceAndEmailsThePdf() throws Exception {
        UUID appointment = UUID.randomUUID();

        create(appointment, "alex@example.com", "fr").andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailStatus").value("PENDING"));

        Invoice invoice = finished(appointment);
        assertThat(invoice.getInvoiceNumber()).matches("INV-\\d{4,}");
        assertThat(invoice.getTotal()).isEqualByComparingTo("34.49");
        assertThat(invoice.getLanguage()).isEqualTo("fr");
        assertThat(invoice.getEmailStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(invoice.getEmailSentAt()).isNotNull();

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(resend).send(message.capture());
        assertThat(message.getValue().to()).isEqualTo("alex@example.com");
        assertThat(message.getValue().subject()).startsWith("Rendez-vous confirmé");
        assertThat(new String(message.getValue().attachment(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void create_answersBeforeTheEmailIsSent() throws Exception {
        CountDownLatch slowResend = new CountDownLatch(1);
        doAnswer(call -> slowResend.await(10, TimeUnit.SECONDS)).when(resend).send(any());
        UUID appointment = UUID.randomUUID();

        try {
            create(appointment, "alex@example.com", "en").andExpect(status().isCreated());
            mvc.perform(get(DELIVERY + appointment).header("X-User-Sub", "auth0|customer"))
                    .andExpect(jsonPath("$.emailStatus").value("PENDING"));
        } finally {
            slowResend.countDown();
        }

        assertThat(finished(appointment).getEmailStatus()).isEqualTo(EmailStatus.SENT);
    }

    @Test
    void everyInvoiceHasItsOwnNumber() throws Exception {
        for (int i = 0; i < 3; i++) {
            create(UUID.randomUUID(), "alex@example.com", "en").andExpect(status().isCreated());
        }

        assertThat(invoices.findAll()).extracting(Invoice::getInvoiceNumber).hasSize(3).doesNotHaveDuplicates();
    }

    @Test
    void theSameAppointmentTwice_keepsOneInvoiceAndSendsOneEmail() throws Exception {
        UUID appointment = UUID.randomUUID();
        create(appointment, "alex@example.com", "en");
        create(appointment, "alex@example.com", "en").andExpect(status().isCreated());
        finished(appointment);

        assertThat(invoices.count()).isOne();
        verify(resend, times(1)).send(any());
    }

    @Test
    void whenTheEmailFails_theInvoiceIsStillSaved() throws Exception {
        doThrow(new EmailNotSentException("Resend answered 403")).when(resend).send(any());
        UUID appointment = UUID.randomUUID();

        create(appointment, "alex@example.com", "en").andExpect(status().isCreated());

        assertThat(finished(appointment).getEmailStatus()).isEqualTo(EmailStatus.FAILED);
    }

    @Test
    void withoutAnEmailAddress_theInvoiceIsSavedButNotSent() throws Exception {
        UUID appointment = UUID.randomUUID();

        create(appointment, null, "en").andExpect(status().isCreated());

        assertThat(finished(appointment).getEmailStatus()).isEqualTo(EmailStatus.FAILED);
        verify(resend, never()).send(any());
    }

    @Test
    void create_needsTheInternalKey() throws Exception {
        String json = body(UUID.randomUUID(), "alex@example.com");

        mvc.perform(post("/internal/invoices").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
        mvc.perform(post("/internal/invoices").header("X-Shop02-Key", "wrong")
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        assertThat(invoices.count()).isZero();
    }

    @Test
    void theCustomerSeesWhereTheirInvoiceWasSent_andNothingElse() throws Exception {
        UUID appointment = UUID.randomUUID();
        create(appointment, "alex@example.com", "en");
        finished(appointment);

        mvc.perform(get(DELIVERY + appointment).header("X-User-Sub", "auth0|customer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.invoiceNumber").isNotEmpty())
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.emailStatus").value("SENT"));
    }

    @Test
    void anotherCustomer_cannotSeeIt() throws Exception {
        UUID appointment = UUID.randomUUID();
        create(appointment, "alex@example.com", "en");

        mvc.perform(get(DELIVERY + appointment).header("X-User-Sub", "auth0|other")).andExpect(status().isNotFound());
        mvc.perform(get(DELIVERY + appointment)).andExpect(status().isNotFound());
    }
}
