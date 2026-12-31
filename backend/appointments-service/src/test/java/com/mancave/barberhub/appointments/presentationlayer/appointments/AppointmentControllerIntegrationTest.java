package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.jayway.jsonpath.JsonPath;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentRepository;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Availability;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.WorkingDay;
import com.mancave.barberhub.appointments.domainclientlayer.BillingClient;
import com.mancave.barberhub.appointments.domainclientlayer.BillingClient.InvoiceRequest;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient;
import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.domainclientlayer.CustomersClient;
import com.mancave.barberhub.appointments.domainclientlayer.CustomersClient.Profile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
class AppointmentControllerIntegrationTest {

    private static final String URL = "/api/v1/appointments";
    private static final UUID HAIRCUT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID SAM = UUID.fromString("22222222-2222-4222-8222-222222222222");
    // The seeded shop hours open Monday at 09:00; next Monday is always in the future.
    private static final LocalDate NEXT_MONDAY = LocalDate.now(ZoneId.of("America/Toronto"))
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Autowired private MockMvc mvc;
    @Autowired private AppointmentRepository appointments;
    @MockBean private JwtDecoder jwtDecoder;
    @MockBean private CatalogClient catalog;
    @MockBean private BarbersClient barbers;
    @MockBean private CustomersClient customers;
    @MockBean private BillingClient billing;

    @BeforeEach
    void setUp() {
        catalogPrice("35.00");
        when(barbers.getActiveBarbers(HAIRCUT)).thenReturn(List.of(new Barber(SAM, "Sam", "Fade")));
        when(barbers.getAvailability(any(), any())).thenReturn(new Availability(SAM,
                List.of(new WorkingDay(1, true, LocalTime.of(10, 0), LocalTime.of(12, 0), null, null)), List.of()));
        customerToken("customer-token", "auth0|customer");
        customerToken("other-token", "auth0|other");
    }

    @AfterEach
    void cleanUp() {
        appointments.deleteAll();
    }

    private void catalogPrice(String price) {
        when(catalog.getService(HAIRCUT)).thenReturn(new CatalogService(HAIRCUT, "Haircut", 30, new BigDecimal(price)));
    }

    private void customerToken(String token, String sub) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token).header("alg", "RS256").subject(sub)
                .claim("https://mancave-barberhub/roles", List.of("CUSTOMER"))
                .claim("https://mancave-barberhub/email", "alex@example.com").build());
    }

    private static String body(String startTime) {
        return """
                {"serviceId": "%s", "barberId": "%s", "date": "%s", "startTime": "%s"}
                """.formatted(HAIRCUT, SAM, NEXT_MONDAY, startTime);
    }

    private ResultActions book(String token, String json) throws Exception {
        return mvc.perform(post(URL).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void confirm_savesTheAppointmentForTheCustomerInTheToken() throws Exception {
        book("customer-token", body("10:30"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appointmentId").isNotEmpty())
                .andExpect(jsonPath("$.serviceName").value("Haircut"))
                .andExpect(jsonPath("$.barberId").value(SAM.toString()))
                .andExpect(jsonPath("$.barberName").value("Sam Fade"))
                .andExpect(jsonPath("$.date").value(NEXT_MONDAY.toString()))
                .andExpect(jsonPath("$.startTime").value("10:30"))
                .andExpect(jsonPath("$.endTime").value("11:00"))
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.price").value(35.00))
                .andExpect(jsonPath("$.status").value("BOOKED"));

        List<Appointment> saved = appointments.findAll();
        assertThat(saved).singleElement().satisfies(a -> {
            assertThat(a.getCustomerSub()).isEqualTo("auth0|customer");
            assertThat(a.getPrice()).isEqualByComparingTo("35.00");
        });
    }

    @Test
    void confirm_asksForAnInvoiceWithTheEmailInTheToken() throws Exception {
        when(customers.findProfile("auth0|customer"))
                .thenReturn(Optional.of(new Profile("Alex", "Martin", "old@example.com")));

        String id = bookedId();

        ArgumentCaptor<InvoiceRequest> request = ArgumentCaptor.forClass(InvoiceRequest.class);
        verify(billing).createInvoice(request.capture());
        assertThat(request.getValue()).isEqualTo(new InvoiceRequest(UUID.fromString(id), "auth0|customer",
                "Alex Martin", "alex@example.com", NEXT_MONDAY, LocalTime.of(10, 30), 30, "Sam Fade", "Haircut",
                new BigDecimal("35.00")));
    }

    @Test
    void whenBillingIsDown_theAppointmentIsStillBooked() throws Exception {
        doThrow(new ResourceAccessException("down")).when(billing).createInvoice(any());

        book("customer-token", body("10:30")).andExpect(status().isCreated());

        assertThat(appointments.count()).isOne();
    }

    @Test
    void aLaterPriceChangeDoesNotChangeTheAppointment() throws Exception {
        book("customer-token", body("10:30")).andExpect(status().isCreated());

        catalogPrice("50.00");

        assertThat(appointments.findAll().getFirst().getPrice()).isEqualByComparingTo("35.00");
    }

    @Test
    void aCustomerIdInTheBodyIsIgnored() throws Exception {
        String json = body("10:30").replace("{", "{\"customerSub\": \"auth0|someone-else\", ");

        book("customer-token", json).andExpect(status().isCreated());

        assertThat(appointments.findAll().getFirst().getCustomerSub()).isEqualTo("auth0|customer");
    }

    @Test
    void aTimeTheListDoesNotOffer_isRefused() throws Exception {
        for (String start : new String[]{"10:15", "11:45", "09:00"}) {
            book("customer-token", body(start))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.message").value("This time isn't available. Pick another time."));
        }
        assertThat(appointments.count()).isZero();
        verify(billing, never()).createInvoice(any());
    }

    @Test
    void withoutToken_isUnauthorized() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("10:30")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void asBarber_isForbidden() throws Exception {
        mvc.perform(post(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BARBER")))
                        .contentType(MediaType.APPLICATION_JSON).content(body("10:30")))
                .andExpect(status().isForbidden());
    }

    @Test
    void withoutAStartTime_isUnprocessable() throws Exception {
        String json = """
                {"serviceId": "%s", "barberId": "%s", "date": "%s"}
                """.formatted(HAIRCUT, SAM, NEXT_MONDAY);

        book("customer-token", json)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.startTime").exists());
        assertThat(appointments.count()).isZero();
    }

    private String bookedId() throws Exception {
        String json = book("customer-token", body("10:30")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.appointmentId");
    }

    @Test
    void theCustomerCanReadTheirAppointment() throws Exception {
        String id = bookedId();

        mvc.perform(get(URL + "/" + id).header("Authorization", "Bearer customer-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentId").value(id))
                .andExpect(jsonPath("$.serviceName").value("Haircut"))
                .andExpect(jsonPath("$.barberName").value("Sam Fade"))
                .andExpect(jsonPath("$.startTime").value("10:30"))
                .andExpect(jsonPath("$.price").value(35.00));
    }

    @Test
    void anotherCustomersAppointment_isNotFound() throws Exception {
        String id = bookedId();

        mvc.perform(get(URL + "/" + id).header("Authorization", "Bearer other-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("We couldn't find this appointment."));
    }

    @Test
    void readingAnAppointment_needsACustomerToken() throws Exception {
        String id = bookedId();

        mvc.perform(get(URL + "/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/" + id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BARBER"))))
                .andExpect(status().isForbidden());
    }
}
