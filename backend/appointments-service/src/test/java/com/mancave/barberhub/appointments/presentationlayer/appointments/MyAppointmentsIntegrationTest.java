package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.mancave.barberhub.appointments.businesslayer.notifications.CancellationNotifier;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// CUST-06: the customer's own appointments, and cancelling one (24 hours' notice by default).
@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
class MyAppointmentsIntegrationTest {

    private static final String URL = "/api/v1/appointments";
    private static final String EMAIL_CLAIM = "https://mancave-barberhub/email";

    @Autowired private MockMvc mvc;
    @Autowired private AppointmentRepository appointments;
    @MockBean private JwtDecoder jwtDecoder;
    @MockBean private CancellationNotifier notifier;

    @BeforeEach
    void setUp() {
        token("customer-token", "auth0|customer", List.of("CUSTOMER"));
        token("other-token", "auth0|other", List.of("CUSTOMER"));
        token("barber-token", "auth0|barber", List.of("BARBER"));
    }

    @AfterEach
    void cleanUp() {
        appointments.deleteAll();
    }

    private void token(String token, String sub, List<String> roles) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token).header("alg", "RS256").subject(sub)
                .claim("https://mancave-barberhub/roles", roles)
                .claim(EMAIL_CLAIM, sub.replace("auth0|", "") + "@example.com").build());
    }

    // A whole half hour, in the shop's time, this many hours from now.
    private Appointment saved(String customerSub, long hoursFromNow) {
        LocalDateTime start = LocalDateTime.now(ZoneId.of("America/Toronto")).plusHours(hoursFromNow)
                .truncatedTo(ChronoUnit.HOURS);
        return appointments.save(Appointment.book(customerSub, UUID.randomUUID(), "Sam Fade", UUID.randomUUID(),
                "Haircut", new BigDecimal("35.00"), 30, start.toLocalDate(), start.toLocalTime(),
                start.toLocalTime().plusMinutes(30), Instant.now()));
    }

    @Test
    void mine_listsOnlyTheCustomersOwnAppointments() throws Exception {
        Appointment nextWeek = saved("auth0|customer", 24 * 7);
        Appointment lastWeek = saved("auth0|customer", -24 * 7);
        saved("auth0|other", 24 * 3);

        mvc.perform(get(URL + "/mine").header("Authorization", "Bearer customer-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationNoticeHours").value(24))
                .andExpect(jsonPath("$.upcoming.length()").value(1))
                .andExpect(jsonPath("$.upcoming[0].appointmentId").value(nextWeek.getAppointmentId().toString()))
                .andExpect(jsonPath("$.upcoming[0].cancellable").value(true))
                .andExpect(jsonPath("$.upcoming[0].cancelDeadline").isNotEmpty())
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.history[0].appointmentId").value(lastWeek.getAppointmentId().toString()))
                .andExpect(jsonPath("$.history[0].cancellable").value(false));
    }

    @Test
    void cancel_freesTheVisitAndEmailsWithTheTokensAddress() throws Exception {
        Appointment appointment = saved("auth0|customer", 24 * 3);

        mvc.perform(post(URL + "/" + appointment.getAppointmentId() + "/cancel")
                        .header("Authorization", "Bearer customer-token").header("Accept-Language", "fr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellable").value(false));

        Appointment reloaded = appointments.findById(appointment.getAppointmentId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(reloaded.getCancelledAt()).isNotNull();
        verify(notifier).appointmentCancelled(any(), eq("customer@example.com"), eq(Locale.FRENCH));
    }

    @Test
    void cancel_lessThan24HoursBefore_isRefused() throws Exception {
        Appointment appointment = saved("auth0|customer", 3);

        mvc.perform(post(URL + "/" + appointment.getAppointmentId() + "/cancel")
                        .header("Authorization", "Bearer customer-token"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("It's too late to cancel this appointment online. Please call the shop."));
        assertThat(appointments.findById(appointment.getAppointmentId()).orElseThrow().getStatus())
                .isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void cancel_twice_isAConflict() throws Exception {
        Appointment appointment = saved("auth0|customer", 24 * 3);
        String url = URL + "/" + appointment.getAppointmentId() + "/cancel";

        mvc.perform(post(url).header("Authorization", "Bearer customer-token")).andExpect(status().isOk());
        mvc.perform(post(url).header("Authorization", "Bearer customer-token"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This appointment is already cancelled."));
    }

    @Test
    void cancel_anotherCustomersAppointment_isNotFoundAndChangesNothing() throws Exception {
        Appointment appointment = saved("auth0|customer", 24 * 3);

        mvc.perform(post(URL + "/" + appointment.getAppointmentId() + "/cancel")
                        .header("Authorization", "Bearer other-token"))
                .andExpect(status().isNotFound());
        assertThat(appointments.findById(appointment.getAppointmentId()).orElseThrow().getStatus())
                .isEqualTo(AppointmentStatus.BOOKED);
        verify(notifier, never()).appointmentCancelled(any(), any(), any());
    }

    @Test
    void onlyCustomersCanListOrCancel() throws Exception {
        Appointment appointment = saved("auth0|customer", 24 * 3);
        String cancel = URL + "/" + appointment.getAppointmentId() + "/cancel";

        mvc.perform(get(URL + "/mine")).andExpect(status().isUnauthorized());
        mvc.perform(post(cancel)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/mine").header("Authorization", "Bearer barber-token"))
                .andExpect(status().isForbidden());
        mvc.perform(post(cancel).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
    }
}
