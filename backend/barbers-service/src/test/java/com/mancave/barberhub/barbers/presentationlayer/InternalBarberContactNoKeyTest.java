package com.mancave.barberhub.barbers.presentationlayer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "SHOP02_INTERNAL_KEY=")
@AutoConfigureMockMvc
class InternalBarberContactNoKeyTest {

    @Autowired private MockMvc mvc;
    @MockBean private JwtDecoder jwtDecoder;

    @Test
    void withoutAConfiguredKey_isUnavailable() throws Exception {
        mvc.perform(get("/internal/barbers/{barberId}/contact", UUID.randomUUID()).header("X-Shop02-Key", ""))
                .andExpect(status().isServiceUnavailable());
    }
}
