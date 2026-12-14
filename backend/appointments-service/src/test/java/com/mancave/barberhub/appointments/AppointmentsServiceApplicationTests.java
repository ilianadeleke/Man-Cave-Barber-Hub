package com.mancave.barberhub.appointments;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AppointmentsServiceApplicationTests {

    @MockBean private JwtDecoder jwtDecoder;

    @Test
    void contextLoads() {
    }
}
