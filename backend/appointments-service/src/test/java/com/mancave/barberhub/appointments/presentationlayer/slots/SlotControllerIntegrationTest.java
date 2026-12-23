package com.mancave.barberhub.appointments.presentationlayer.slots;

import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Availability;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.WorkingDay;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.utils.exceptions.DependencyUnavailableException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
class SlotControllerIntegrationTest {

    private static final String URL = "/api/v1/appointments/slots";
    private static final UUID HAIRCUT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID SAM = UUID.fromString("22222222-2222-4222-8222-222222222222");
    // The seeded shop hours open Monday at 09:00; next Monday is always in the future.
    private static final LocalDate NEXT_MONDAY = LocalDate.now(ZoneId.of("America/Toronto"))
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Autowired private MockMvc mvc;
    @MockBean private JwtDecoder jwtDecoder;
    @MockBean private CatalogClient catalog;
    @MockBean private BarbersClient barbers;

    @BeforeEach
    void setUp() {
        when(catalog.getService(HAIRCUT)).thenReturn(new CatalogService(HAIRCUT, "Haircut", 30, new BigDecimal("35.00")));
        when(barbers.getActiveBarbers(HAIRCUT)).thenReturn(List.of(new Barber(SAM, "Sam", "Fade")));
        when(barbers.getAvailability(any(), any())).thenReturn(new Availability(SAM,
                List.of(new WorkingDay(1, true, LocalTime.of(10, 0), LocalTime.of(11, 0), null, null)), List.of()));
        when(jwtDecoder.decode("customer-token")).thenReturn(Jwt.withTokenValue("customer-token")
                .header("alg", "RS256").subject("auth0|customer")
                .claim("https://mancave-barberhub/roles", List.of("CUSTOMER")).build());
    }

    private static String query(UUID barberId) {
        return URL + "?serviceId=" + HAIRCUT + "&date=" + NEXT_MONDAY + (barberId == null ? "" : "&barberId=" + barberId);
    }

    @Test
    void withoutToken_isUnauthorized() throws Exception {
        mvc.perform(get(query(SAM))).andExpect(status().isUnauthorized());
    }

    @Test
    void asBarberOrAdmin_isForbidden() throws Exception {
        for (String role : new String[]{"ROLE_BARBER", "ROLE_ADMIN"}) {
            mvc.perform(get(query(SAM)).with(jwt().authorities(new SimpleGrantedAuthority(role))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void asCustomer_returnsTheFreeSlotsAndPassesTheTokenOn() throws Exception {
        mvc.perform(get(query(SAM)).header("Authorization", "Bearer customer-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(NEXT_MONDAY.toString()))
                .andExpect(jsonPath("$.serviceName").value("Haircut"))
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.price").value(35.00))
                .andExpect(jsonPath("$.slots.length()").value(2))
                .andExpect(jsonPath("$.slots[0].startTime").value("10:00"))
                .andExpect(jsonPath("$.slots[0].endTime").value("10:30"))
                .andExpect(jsonPath("$.slots[0].barberId").value(SAM.toString()))
                .andExpect(jsonPath("$.slots[0].barberName").value("Sam Fade"));

        verify(barbers).getAvailability(SAM, "Bearer customer-token");
    }

    @Test
    void withoutBarberId_returnsNoPreferenceSlots() throws Exception {
        mvc.perform(get(query(null)).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots[0].barberName").value("Sam Fade"));
    }

    @Test
    void withoutDate_isBadRequest() throws Exception {
        mvc.perform(get(URL + "?serviceId=" + HAIRCUT)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void withAnInvalidDate_isUnprocessable() throws Exception {
        mvc.perform(get(URL + "?serviceId=" + HAIRCUT + "&date=next-monday")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void unknownService_isNotFoundInTheCustomersLanguage() throws Exception {
        when(catalog.getService(HAIRCUT)).thenThrow(new NotFoundException("error.slots.serviceNotFound"));

        mvc.perform(get(query(SAM)).header("Accept-Language", "fr")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ce service n’existe pas ou ne peut pas être réservé."));
    }

    @Test
    void whenBarbersServiceIsDown_isServiceUnavailable() throws Exception {
        when(barbers.getActiveBarbers(HAIRCUT)).thenThrow(new DependencyUnavailableException("error.slots.unavailable"));

        mvc.perform(get(query(SAM)).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message")
                        .value("We can't show the free times right now. Please try again in a minute."));
    }

    @Test
    void week_returnsSevenDaysWithWorkingHoursAndSlots() throws Exception {
        mvc.perform(get(URL + "/week?serviceId=" + HAIRCUT + "&from=" + NEXT_MONDAY)
                        .header("Authorization", "Bearer customer-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stepMinutes").value(30))
                .andExpect(jsonPath("$.price").value(35.00))
                .andExpect(jsonPath("$.days.length()").value(7))
                .andExpect(jsonPath("$.days[0].date").value(NEXT_MONDAY.toString()))
                .andExpect(jsonPath("$.days[0].workingHours[0].barberId").value(SAM.toString()))
                .andExpect(jsonPath("$.days[0].workingHours[0].startTime").value("10:00"))
                .andExpect(jsonPath("$.days[0].workingHours[0].endTime").value("11:00"))
                .andExpect(jsonPath("$.days[0].slots[1].startTime").value("10:30"))
                .andExpect(jsonPath("$.days[1].slots.length()").value(0));

        verify(barbers).getAvailability(SAM, "Bearer customer-token");
    }

    @Test
    void week_asBarber_isForbidden() throws Exception {
        mvc.perform(get(URL + "/week?serviceId=" + HAIRCUT + "&from=" + NEXT_MONDAY)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BARBER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void week_withoutFrom_isBadRequest() throws Exception {
        mvc.perform(get(URL + "/week?serviceId=" + HAIRCUT)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isBadRequest());
    }
}
