package com.mancave.barberhub.appointments.presentationlayer.shophours;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopClosedDate;
import com.mancave.barberhub.appointments.dataaccesslayer.shophours.ShopClosedDateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
@Transactional
class ShopHoursIntegrationTest {
    private static final String URL = "/api/v1/shop-hours";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private ShopClosedDateRepository dates;
    @MockBean private JwtDecoder jwtDecoder;

    private ObjectNode week() throws Exception {
        var body = mapper.createObjectNode();
        var result = mvc.perform(get(URL)).andExpect(status().isOk()).andReturn();
        body.set("weeklyHours", mapper.readTree(result.getResponse().getContentAsString()).get("weeklyHours"));
        return body;
    }

    private static LocalDate today() { return LocalDate.now(ZoneId.of("America/Toronto")); }

    @Test
    void publicReadReturnsOrderedWeekAndOnlyUpcomingDates() throws Exception {
        dates.saveAndFlush(new ShopClosedDate(today().minusDays(3), "Past"));
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyHours.length()").value(7))
                .andExpect(jsonPath("$.weeklyHours[0].dayOfWeek").value(1))
                .andExpect(jsonPath("$.weeklyHours[6].dayOfWeek").value(7))
                .andExpect(jsonPath("$.closedDates[?(@.reason == 'Past')]").isEmpty());
    }

    @Test
    void adminUpdatesAndClosesDayUsingAuth0Claim() throws Exception {
        var body = week();
        var monday = (ObjectNode) body.get("weeklyHours").get(0);
        monday.put("openTime", "10:00").put("closeTime", "18:00").put("closed", false);
        var saturday = (ObjectNode) body.get("weeklyHours").get(5);
        saturday.put("closed", true);
        when(jwtDecoder.decode("admin-token")).thenReturn(Jwt.withTokenValue("admin-token")
                .header("alg", "RS256").subject("auth0|admin")
                .claim("https://mancave-barberhub/roles", List.of("ADMIN")).build());
        mvc.perform(put(URL).header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.weeklyHours[5].closed").value(true));
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyHours[0].openTime").value(org.hamcrest.Matchers.startsWith("10:00")))
                .andExpect(jsonPath("$.weeklyHours[5].openTime").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"09:00", "08:00"})
    void invalidTimeRangeReturns400AndDoesNotChangeSchedule(String closing) throws Exception {
        var body = week();
        var monday = (ObjectNode) body.get("weeklyHours").get(0);
        monday.put("openTime", "09:00").put("closeTime", closing).put("closed", false);
        mvc.perform(put(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get(URL)).andExpect(jsonPath("$.weeklyHours[0].closeTime")
                .value(org.hamcrest.Matchers.startsWith("19:00")));
    }

    @Test
    void invalidWeekAndFrenchError() throws Exception {
        var body = week();
        ((ObjectNode) body.get("weeklyHours").get(1)).put("dayOfWeek", 1);
        mvc.perform(put(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .header("Accept-Language", "fr").contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("sept jours")));
    }

    @Test
    void holidayLifecycleAndDuplicateConflict() throws Exception {
        LocalDate date = today().plusYears(10);
        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        String body = mapper.createObjectNode().put("closedDate", date.toString()).put("reason", "Holiday").toString();
        mvc.perform(post(URL + "/closed-dates").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.closedDate").value(date.toString()));
        mvc.perform(post(URL + "/closed-dates").with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(delete(URL + "/closed-dates/" + date).with(admin)).andExpect(status().isNoContent());
        assertThat(dates.existsById(date)).isFalse();
        mvc.perform(delete(URL + "/closed-dates/" + date).with(admin)).andExpect(status().isNotFound());
    }

    @Test
    void invalidClosedDateReturns400() throws Exception {
        String body = mapper.createObjectNode().put("closedDate", today().minusDays(1).toString()).toString();
        mvc.perform(post(URL + "/closed-dates").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER", "BARBER"})
    void nonAdminsCannotModifyAnyShopHoursResource(String role) throws Exception {
        var user = jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
        mvc.perform(put(URL).with(user)).andExpect(status().isForbidden());
        mvc.perform(post(URL + "/closed-dates").with(user)).andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/closed-dates/2099-01-01").with(user)).andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotModifyAnyShopHoursResource() throws Exception {
        mvc.perform(put(URL)).andExpect(status().isUnauthorized());
        mvc.perform(post(URL + "/closed-dates")).andExpect(status().isUnauthorized());
        mvc.perform(delete(URL + "/closed-dates/2099-01-01")).andExpect(status().isUnauthorized());
    }


    @ParameterizedTest
    @ValueSource(strings = {
            "  Christmas  ",
            "<b>Christmas</b>",
            "<script>alert(1)</script>Christmas"
    })
    void holidayReasonIsSanitized(String reason) throws Exception {
        LocalDate date = today().plusYears(10);

        String body = mapper.createObjectNode()
                .put("closedDate", date.toString())
                .put("reason", reason)
                .toString();

        mvc.perform(post(URL + "/closed-dates")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reason").value("Christmas"));

        assertThat(dates.findById(date).orElseThrow().getReason())
                .isEqualTo("Christmas");
    }

    @Test
    void overlongHolidayReasonReturns400() throws Exception {
        LocalDate date = today().plusYears(10);

        String body = mapper.createObjectNode()
                .put("closedDate", date.toString())
                .put("reason", "x".repeat(256))
                .toString();

        mvc.perform(post(URL + "/closed-dates")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        assertThat(dates.existsById(date)).isFalse();
    }

}
