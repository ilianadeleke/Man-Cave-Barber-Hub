package com.mancave.barberhub.appointments.businesslayer.notifications;

import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.domainclientlayer.BarberContactClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;


@Slf4j
@Component
public class CancellationNotifier {

    static final Locale FRENCH = Locale.FRENCH;
    static final Locale ENGLISH = Locale.ENGLISH;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MessageSource messages;
    private final BarberContactClient barberContacts;
    private final String mailHost;
    private final String mailFrom;

    public CancellationNotifier(ObjectProvider<JavaMailSender> mailSender, MessageSource messages,
                                BarberContactClient barberContacts,
                                @Value("${spring.mail.host:}") String mailHost,
                                @Value("${app.mail.from:noreply@mancave-barberhub.com}") String mailFrom) {
        this.mailSender = mailSender;
        this.messages = messages;
        this.barberContacts = barberContacts;
        this.mailHost = mailHost;
        this.mailFrom = mailFrom;
    }

    public void appointmentCancelled(Appointment appointment, String customerEmail, Locale customerLocale) {
        JavaMailSender sender = mailHost.isBlank() ? null : mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Mail is not set up (MAIL_HOST): no cancellation emails for appointment {}",
                    appointment.getAppointmentId());
            return;
        }

        if (customerEmail == null || customerEmail.isBlank()) {
            log.warn("No customer email in the token: no cancellation email to the customer of appointment {}",
                    appointment.getAppointmentId());
        } else {
            Locale locale = isFrench(customerLocale) ? FRENCH : ENGLISH;
            send(sender, appointment, customerEmail,
                    text("email.cancellation.customer.subject", appointment, locale),
                    text("email.cancellation.customer.body", appointment, locale));
        }

        barberContacts.findContact(appointment.getBarberId()).ifPresent(barber -> send(sender, appointment,
                barber.email(),
                text("email.cancellation.barber.subject", appointment, FRENCH) + " / "
                        + text("email.cancellation.barber.subject", appointment, ENGLISH),
                text("email.cancellation.barber.body", appointment, FRENCH) + "\n\n----------\n\n"
                        + text("email.cancellation.barber.body", appointment, ENGLISH)));
    }

    private static boolean isFrench(Locale locale) {
        return locale != null && FRENCH.getLanguage().equals(locale.getLanguage());
    }

    private String text(String key, Appointment appointment, Locale locale) {
        Object[] args = {
                appointment.getAppointmentDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                        .withLocale(locale)),
                appointment.getServiceName(),
                appointment.getBarberName(),
                appointment.getStartTime().format(TIME)
        };
        return messages.getMessage(key, args, locale);
    }

    private void send(JavaMailSender sender, Appointment appointment, String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
        } catch (MailException ex) {
            log.warn("A cancellation email for appointment {} was not sent: {}", appointment.getAppointmentId(),
                    ex.getClass().getSimpleName());
        }
    }
}
