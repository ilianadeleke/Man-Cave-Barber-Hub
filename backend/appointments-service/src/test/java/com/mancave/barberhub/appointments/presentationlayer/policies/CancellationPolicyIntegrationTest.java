package com.mancave.barberhub.appointments.presentationlayer.policies;

import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// CUST-06: Admin > Settings > Cancellations.
@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
class CancellationPolicyIntegrationTest {

    private static final String URL = "/api/v1/shop-hours/cancellation-policy";

    @Autowired private MockMvc mvc;
    @Autowired private ShopPolicyRepository policies;
    @MockBean private JwtDecoder jwtDecoder;

    @AfterEach
    void backToTheDefault() throws Exception {
        mvc.perform(save(24).with(admin()));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static MockHttpServletRequestBuilder save(Object hours) {
        return put(URL).contentType(MediaType.APPLICATION_JSON).content("{\"noticeHours\": " + hours + "}");
    }

    @Test
    void theDefaultIs24Hours() throws Exception {
        mvc.perform(get(URL).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noticeHours").value(24))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void theAdminChangesTheNotice() throws Exception {
        mvc.perform(save(48).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noticeHours").value(48));

        assertThat(policies.findById(1).orElseThrow().getCancellationNoticeHours()).isEqualTo(48);
    }

    @Test
    void aNoticeOutsideZeroToOneWeek_isRefused() throws Exception {
        for (Object hours : new Object[]{-1, 169, null, "\"abc\""}) {
            mvc.perform(save(hours).with(admin())).andExpect(status().isUnprocessableEntity());
        }
        mvc.perform(save(169).with(admin()))
                .andExpect(jsonPath("$.fieldErrors.noticeHours").value("error.policies.noticeRange"));
        assertThat(policies.findById(1).orElseThrow().getCancellationNoticeHours()).isEqualTo(24);
    }

    @Test
    void onlyTheAdmin() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        mvc.perform(save(48).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BARBER"))))
                .andExpect(status().isForbidden());
    }
}
