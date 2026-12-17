package com.mancave.barberhub.barbers.presentationlayer.availability;

import com.mancave.barberhub.barbers.config.SecurityConfig;
import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberContactInfo;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.dataaccesslayer.CommissionRate;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.TimeOffRepository;
import com.mancave.barberhub.barbers.domainclientlayer.EmployeeDependenciesClient;
import com.mancave.barberhub.barbers.domainclientlayer.ShopHoursClient;
import com.mancave.barberhub.barbers.domainclientlayer.ShopHoursClient.ShopDay;
import com.mancave.barberhub.barbers.utils.exceptions.ShopHoursUnavailableException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AvailabilityControllerIntegrationTest {

    private static final String BASE_URL = "/api/v1/barbers";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Toronto"));

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private ShopHoursClient shopHoursClient;

    @MockBean
    private EmployeeDependenciesClient employeeDependenciesClient;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BarberRepository barberRepository;

    @Autowired
    private TimeOffRepository timeOffRepository;

    private final ObjectMapper mapper = new ObjectMapper();

    private Barber marco;
    private Barber leo;

    @BeforeEach
    void setUp() {
        marco = barberRepository.saveAndFlush(barber("Marco", "marco@example.com"));
        leo = barberRepository.saveAndFlush(barber("Leo", "leo@example.com"));
        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco@example.com"))
                .thenReturn(Optional.of(marco.getBarberId()));
        when(employeeDependenciesClient.findLinkedBarberId("auth0|leo@example.com"))
                .thenReturn(Optional.of(leo.getBarberId()));
        List<ShopDay> shop = new ArrayList<>();
        IntStream.rangeClosed(1, 5)
                .forEach(day -> shop.add(new ShopDay(day, LocalTime.of(10, 0), LocalTime.of(19, 0), false)));
        shop.add(new ShopDay(6, LocalTime.of(10, 0), LocalTime.of(18, 0), false));
        shop.add(new ShopDay(7, null, null, true));
        when(shopHoursClient.getWeeklyHours()).thenReturn(shop);
    }

    private static Barber barber(String firstName, String email) {
        return new Barber(firstName, "Tremblay", new BarberContactInfo(email, "5145550100"),
                new CommissionRate(new BigDecimal("60"), new BigDecimal("40")), BarberStatusEnum.ACTIVE,
                null, null, Set.of());
    }

    private static JwtRequestPostProcessor as(String role, String email) {
        return jwt().jwt(token -> token.subject("auth0|" + email).claim(SecurityConfig.EMAIL_CLAIM, email))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor barberMarco() {
        return as("BARBER", "marco@example.com");
    }

    private static JwtRequestPostProcessor barberLeo() {
        return as("BARBER", "leo@example.com");
    }

    private static JwtRequestPostProcessor admin() {
        return as("ADMIN", "owner@example.com");
    }

    private static String week(String saturdayEnd) {
        return """
                {"days": [
                  {"dayOfWeek": 1, "working": true, "startTime": "10:00", "endTime": "19:00",
                   "breakStart": "13:00", "breakEnd": "13:30"},
                  {"dayOfWeek": 2, "working": true, "startTime": "10:00", "endTime": "19:00"},
                  {"dayOfWeek": 3, "working": false},
                  {"dayOfWeek": 4, "working": true, "startTime": "12:00", "endTime": "19:00"},
                  {"dayOfWeek": 5, "working": true, "startTime": "10:00", "endTime": "19:00"},
                  {"dayOfWeek": 6, "working": true, "startTime": "10:00", "endTime": "%s"},
                  {"dayOfWeek": 7, "working": false}
                ]}
                """.formatted(saturdayEnd);
    }

    private static String timeOff(LocalDate start, LocalDate end) {
        return """
                {"startDate": "%s", "endDate": "%s", "fullDay": true, "reason": "Dentist"}
                """.formatted(start, end);
    }

    private String addTimeOffAsMarco() throws Exception {
        String body = mockMvc.perform(post(BASE_URL + "/me/time-off").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(timeOff(TODAY.plusDays(5), TODAY.plusDays(5))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(body);
        return node.get("timeOffId").asText();
    }

    @Test
    void barber_readsOwnAvailability_withEveryDayOffAtFirst() throws Exception {
        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()))
                .andExpect(jsonPath("$.weeklyHours.length()").value(7))
                .andExpect(jsonPath("$.weeklyHours[0].working").value(false))
                .andExpect(jsonPath("$.timeOff.length()").value(0));
    }

    @Test
    void barberUsesLinkedIdEvenAfterContactEmailChanges() throws Exception {
        marco.updateProfile(marco.getFirstName(), marco.getLastName(),
                new BarberContactInfo("new-contact@example.com", "5145550100"),
                marco.getCommissionRate(), marco.getBio(), marco.getProfilePhotoUrl(), marco.getServiceIds());
        barberRepository.saveAndFlush(marco);
        leo.updateProfile(leo.getFirstName(), leo.getLastName(),
                new BarberContactInfo("marco@example.com", "5145550100"),
                leo.getCommissionRate(), leo.getBio(), leo.getProfilePhotoUrl(), leo.getServiceIds());
        barberRepository.saveAndFlush(leo);

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()));
        mockMvc.perform(get(BASE_URL + "/" + leo.getBarberId() + "/availability").with(barberMarco()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(barberMarco()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()));
    }

    @Test
    void barber_savesOwnWeek_andCustomersSeeIt() throws Exception {
        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyHours[0].breakStart").value(containsString("13:00")))
                .andExpect(jsonPath("$.weeklyHours[2].working").value(false));

        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability")
                        .with(as("CUSTOMER", "client@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyHours[3].startTime").value(containsString("12:00")))
                .andExpect(jsonPath("$.weeklyHours[5].endTime").value(containsString("18:00")));
    }

    @Test
    void barber_savingTwice_replacesTheWeek() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(week("17:00")))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(jsonPath("$.weeklyHours[5].endTime").value(containsString("17:00")));
    }

    @Test
    void hoursOutsideShopHours_areRejectedWith400AndAClearMessage() throws Exception {
        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("19:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("On Saturday, the shop is open from 10:00 to 18:00. Choose hours inside that range."));
    }

    @Test
    void hoursOutsideShopHours_messageIsInFrench() throws Exception {
        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("19:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Le samedi, le salon est ouvert de 10:00 à 18:00. Choisissez des heures dans cette plage."));
    }

    @Test
    void weekWithMissingDays_isInvalid() throws Exception {
        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"days\": [{\"dayOfWeek\": 1, \"working\": false}]}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shopHoursDown_isServiceUnavailable() throws Exception {
        when(shopHoursClient.getWeeklyHours())
                .thenThrow(new ShopHoursUnavailableException("error.availability.shopHoursUnavailable"));

        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("The shop hours could not be loaded. Try again in a moment."));
    }

    @Test
    void barber_cannotChangeAnotherBarbersHours() throws Exception {
        mockMvc.perform(put(BASE_URL + "/" + leo.getBarberId() + "/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(BASE_URL + "/" + leo.getBarberId() + "/availability").with(barberLeo()))
                .andExpect(jsonPath("$.weeklyHours[0].working").value(false));
    }

    @Test
    void admin_canChangeAnyBarbersHours() throws Exception {
        mockMvc.perform(put(BASE_URL + "/" + leo.getBarberId() + "/availability").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(leo.getBarberId().toString()))
                .andExpect(jsonPath("$.weeklyHours[0].working").value(true));
    }

    @Test
    void admin_unknownBarber_isNotFound() throws Exception {
        mockMvc.perform(put(BASE_URL + "/" + UUID.randomUUID() + "/availability").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isNotFound());
    }

    @Test
    void customer_cannotUseBarberEndpoints() throws Exception {
        mockMvc.perform(put(BASE_URL + "/me/availability").with(as("CUSTOMER", "marco@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymous_cannotReadAvailability() throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void barberWithoutProfile_isNotFound() throws Exception {
        mockMvc.perform(get(BASE_URL + "/me/availability").with(as("BARBER", "unknown@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void inactiveBarberCannotReadOrModifyOwnAvailabilityEvenWithValidRole() throws Exception {
        String timeOffId = addTimeOffAsMarco();
        marco.deactivate();
        barberRepository.saveAndFlush(marco);

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(barberMarco()))
                .andExpect(status().isNotFound());
        for (String path : List.of("/me/availability", "/me/availability/check")) {
            var request = path.endsWith("/check") ? post(BASE_URL + path) : put(BASE_URL + path);
            mockMvc.perform(request.with(barberMarco()).contentType(MediaType.APPLICATION_JSON)
                            .content(week("18:00")))
                    .andExpect(status().isNotFound());
        }
        for (String path : List.of("/me/time-off", "/me/time-off/check")) {
            mockMvc.perform(post(BASE_URL + path).with(barberMarco()).contentType(MediaType.APPLICATION_JSON)
                            .content(timeOff(TODAY.plusDays(8), TODAY.plusDays(8))))
                    .andExpect(status().isNotFound());
        }
        mockMvc.perform(delete(BASE_URL + "/me/time-off/" + timeOffId).with(barberMarco()))
                .andExpect(status().isNotFound());
        assertThat(timeOffRepository.findById(UUID.fromString(timeOffId))).isPresent();
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeOff[0].timeOffId").value(timeOffId));
    }

    @Test
    void legacyBarberNeedsAnExplicitLinkEvenWhenEmailMatches() throws Exception {
        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco@example.com"))
                .thenReturn(Optional.empty());
        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(status().isNotFound());

        when(employeeDependenciesClient.findLinkedBarberId("auth0|marco@example.com"))
                .thenReturn(Optional.of(marco.getBarberId()));
        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()));
    }

    @Test
    void barber_addsListsAndRemovesOwnTimeOff() throws Exception {
        String timeOffId = addTimeOffAsMarco();

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(jsonPath("$.timeOff[0].timeOffId").value(timeOffId))
                .andExpect(jsonPath("$.timeOff[0].fullDay").value(true))
                .andExpect(jsonPath("$.timeOff[0].reason").value("Dentist"));

        mockMvc.perform(delete(BASE_URL + "/me/time-off/" + timeOffId).with(barberMarco()))
                .andExpect(status().isNoContent());

        assertThat(timeOffRepository.findById(UUID.fromString(timeOffId))).isEmpty();
    }

    @Test
    void timeOffReason_isHiddenFromCustomers() throws Exception {
        addTimeOffAsMarco();

        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability")
                        .with(as("CUSTOMER", "client@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeOff[0].fullDay").value(true))
                .andExpect(jsonPath("$.timeOff[0].reason").doesNotExist());
    }

    @Test
    void barber_cannotReadAnotherBarbersAvailabilityByChangingTheIdInTheUrl() throws Exception {
        addTimeOffAsMarco();

        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(barberLeo()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only see your own availability."))
                .andExpect(jsonPath("$.timeOff").doesNotExist());
    }

    @Test
    void barber_readingAnotherBarbersAvailability_messageIsInFrench() throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(barberLeo())
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Vous pouvez seulement voir vos propres disponibilités."));
    }

    @Test
    void barber_readsOwnAvailabilityById() throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(barberMarco()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()));
    }

    @Test
    void barberIdInTheBody_onlyChangesTheCallersOwnWeek() throws Exception {
        String body = week("18:00").replaceFirst("\\{", "{\"barberId\": \"" + leo.getBarberId() + "\", ");

        mockMvc.perform(put(BASE_URL + "/me/availability").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(marco.getBarberId().toString()));

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberLeo()))
                .andExpect(jsonPath("$.weeklyHours[0].working").value(false));
    }

    @Test
    void barberIdInTheBody_onlyAddsTimeOffForTheCaller() throws Exception {
        String body = timeOff(TODAY.plusDays(3), TODAY.plusDays(3))
                .replaceFirst("\\{", "{\"barberId\": \"" + leo.getBarberId() + "\", ");

        mockMvc.perform(post(BASE_URL + "/me/time-off").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberLeo()))
                .andExpect(jsonPath("$.timeOff.length()").value(0));
        mockMvc.perform(get(BASE_URL + "/me/availability").with(barberMarco()))
                .andExpect(jsonPath("$.timeOff.length()").value(1));
    }

    @Test
    void timeOffReason_isVisibleToAdmin() throws Exception {
        addTimeOffAsMarco();

        mockMvc.perform(get(BASE_URL + "/" + marco.getBarberId() + "/availability").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeOff[0].reason").value("Dentist"));
    }

    @Test
    void barber_cannotRemoveAnotherBarbersTimeOff() throws Exception {
        String timeOffId = addTimeOffAsMarco();

        mockMvc.perform(delete(BASE_URL + "/me/time-off/" + timeOffId).with(barberLeo()))
                .andExpect(status().isNotFound());

        assertThat(timeOffRepository.findById(UUID.fromString(timeOffId))).isPresent();
    }

    @Test
    void barber_cannotAddTimeOffForAnotherBarber() throws Exception {
        mockMvc.perform(post(BASE_URL + "/" + leo.getBarberId() + "/time-off").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(timeOff(TODAY.plusDays(1), TODAY.plusDays(2))))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canAddAndRemoveAnyBarbersTimeOff() throws Exception {
        String body = mockMvc.perform(post(BASE_URL + "/" + leo.getBarberId() + "/time-off").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(timeOff(TODAY.plusDays(1), TODAY.plusDays(2))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String timeOffId = mapper.readTree(body).get("timeOffId").asText();

        mockMvc.perform(delete(BASE_URL + "/" + leo.getBarberId() + "/time-off/" + timeOffId).with(admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void timeOffInThePast_isRejectedWith400() throws Exception {
        mockMvc.perform(post(BASE_URL + "/me/time-off").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(timeOff(TODAY.minusDays(3), TODAY.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Time off cannot start in the past."));
    }

    @Test
    void checks_reportNoAffectedAppointmentsForNow() throws Exception {
        mockMvc.perform(post(BASE_URL + "/me/availability/check").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(week("18:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedAppointments").value(0));

        mockMvc.perform(post(BASE_URL + "/me/time-off/check").with(barberMarco())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(timeOff(TODAY.plusDays(1), TODAY.plusDays(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedAppointments").value(0));
    }
}
