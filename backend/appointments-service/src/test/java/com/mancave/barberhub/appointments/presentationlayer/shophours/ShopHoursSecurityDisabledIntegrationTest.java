package com.mancave.barberhub.appointments.presentationlayer.shophours;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.security.enabled=false")
@AutoConfigureMockMvc
@Transactional
class ShopHoursSecurityDisabledIntegrationTest {
    private static final String URL = "/api/v1/shop-hours";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void localDevelopmentAllowsWritesWithoutJwt() throws Exception {
        var result = mvc.perform(get(URL)).andExpect(status().isOk()).andReturn();
        var body = mapper.createObjectNode();
        body.set("weeklyHours", mapper.readTree(result.getResponse().getContentAsString()).get("weeklyHours"));
        var monday = (ObjectNode) body.get("weeklyHours").get(0);
        monday.put("openTime", "10:00").put("closeTime", "18:00").put("closed", false);

        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyHours[0].openTime").value(org.hamcrest.Matchers.startsWith("10:00")));

        LocalDate date = LocalDate.now(ZoneId.of("America/Toronto")).plusYears(10);
        String holiday = mapper.createObjectNode().put("closedDate", date.toString()).put("reason", "Local test").toString();
        mvc.perform(post(URL + "/closed-dates").header("Authorization", "Bearer invalid-local-token")
                        .contentType(MediaType.APPLICATION_JSON).content(holiday))
                .andExpect(status().isCreated());
        mvc.perform(delete(URL + "/closed-dates/" + date)).andExpect(status().isNoContent());
    }
}
