package com.mancave.barberhub.appointments.businesslayer.notifications;

import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.domainclientlayer.BarberContactClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarberContactClient.BarberContact;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CancellationNotifierTest {

    private static final UUID SAM = UUID.randomUUID();

    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final BarberContactClient barbers = mock(BarberContactClient.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
    private final ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
    private final Appointment appointment = Appointment.book("auth0|customer", SAM, "Sam Fade", UUID.randomUUID(),
            "Haircut", new BigDecimal("35.00"), 30, LocalDate.of(2099, 1, 5), LocalTime.of(14, 0),
            LocalTime.of(14, 30), Instant.parse("2099-01-01T12:00:00Z"));

    @BeforeEach
    void setUp() {
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(barbers.findContact(SAM)).thenReturn(Optional.of(new BarberContact(SAM, "Sam", "sam@example.com")));
    }

    private CancellationNotifier notifier(String mailHost) {
        return new CancellationNotifier(provider, messages, barbers, mailHost, "shop@example.com");
    }

    private List<SimpleMailMessage> sent(int count) {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, times(count)).send(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void emailsTheCustomerInTheirLanguageAndTheBarberInBoth() {
        notifier("smtp.example.com").appointmentCancelled(appointment, "alex@example.com", Locale.CANADA_FRENCH);

        List<SimpleMailMessage> mails = sent(2);
        SimpleMailMessage customer = mails.get(0);
        assertThat(customer.getTo()).containsExactly("alex@example.com");
        assertThat(customer.getFrom()).isEqualTo("shop@example.com");
        assertThat(customer.getSubject()).isEqualTo("Votre rendez-vous du lundi 5 janvier 2099 est annulé");
        assertThat(customer.getText()).contains("Haircut avec Sam Fade le lundi 5 janvier 2099 à 14:00");

        SimpleMailMessage barber = mails.get(1);
        assertThat(barber.getTo()).containsExactly("sam@example.com");
        assertThat(barber.getSubject()).contains("Rendez-vous annulé").contains("Appointment cancelled");
        assertThat(barber.getText()).contains("Le client a annulé").contains("The customer cancelled");
    }

    @Test
    void anEnglishCustomerGetsTheEnglishEmail() {
        notifier("smtp.example.com").appointmentCancelled(appointment, "alex@example.com", Locale.ENGLISH);

        assertThat(sent(2).get(0).getSubject()).isEqualTo("Your appointment on Monday, January 5, 2099 is cancelled");
    }

    @Test
    void withoutMailSetUp_nothingIsSent() {
        notifier("").appointmentCancelled(appointment, "alex@example.com", Locale.ENGLISH);

        verifyNoInteractions(sender, barbers);
    }

    @Test
    void withoutACustomerEmail_onlyTheBarberIsEmailed() {
        notifier("smtp.example.com").appointmentCancelled(appointment, null, Locale.ENGLISH);

        assertThat(sent(1).get(0).getTo()).containsExactly("sam@example.com");
    }

    @Test
    void withoutTheBarbersEmail_onlyTheCustomerIsEmailed() {
        when(barbers.findContact(SAM)).thenReturn(Optional.empty());

        notifier("smtp.example.com").appointmentCancelled(appointment, "alex@example.com", null);

        assertThat(sent(1).get(0).getTo()).containsExactly("alex@example.com");
    }

    @Test
    void aFailedEmailDoesNotStopTheOtherOne() {
        doThrow(new MailSendException("down")).doNothing().when(sender).send(any(SimpleMailMessage.class));

        notifier("smtp.example.com").appointmentCancelled(appointment, "alex@example.com", Locale.ENGLISH);

        sent(2);
    }
}
