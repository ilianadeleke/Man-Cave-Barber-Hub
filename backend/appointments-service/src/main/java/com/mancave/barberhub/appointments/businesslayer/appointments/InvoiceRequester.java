package com.mancave.barberhub.appointments.businesslayer.appointments;

import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.domainclientlayer.BillingClient;
import com.mancave.barberhub.appointments.domainclientlayer.BillingClient.InvoiceRequest;
import com.mancave.barberhub.appointments.domainclientlayer.CustomersClient;
import com.mancave.barberhub.appointments.domainclientlayer.CustomersClient.Profile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceRequester {

    private final CustomersClient customers;
    private final BillingClient billing;

    public void request(Appointment appointment, String loginEmail) {
        Optional<Profile> profile = customers.findProfile(appointment.getCustomerSub());
        String email = loginEmail == null || loginEmail.isBlank()
                ? profile.map(Profile::email).orElse(null)
                : loginEmail;
        try {
            billing.createInvoice(new InvoiceRequest(appointment.getAppointmentId(), appointment.getCustomerSub(),
                    profile.map(Profile::fullName).orElse(null), email, appointment.getAppointmentDate(),
                    appointment.getStartTime(), appointment.getDurationMinutes(), appointment.getBarberName(),
                    appointment.getServiceName(), appointment.getPrice()));
        } catch (RestClientException ex) {
            log.error("No confirmation invoice for appointment {}: {}", appointment.getAppointmentId(),
                    ex.getClass().getSimpleName());
        }
    }
}
