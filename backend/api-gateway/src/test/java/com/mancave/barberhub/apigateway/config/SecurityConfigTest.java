package com.mancave.barberhub.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

/**
 * Checks the MCBH-15 role rules with security turned on. The services are not running,
 * so a request that passes security fails afterwards with a 5xx when the gateway tries to
 * forward it: "not 401 and not 403" means the rule let it through.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.security.enabled=true",
                // Nothing listens here, so forwarding fails fast instead of hanging.
                "CUSTOMERS_SERVICE_URL=http://localhost:1",
                "APPOINTMENTS_SERVICE_URL=http://localhost:1"
        })
@AutoConfigureWebTestClient
class SecurityConfigTest {

    private static final String EMAIL_VERIFIED = "https://mancave-barberhub/email_verified";

    @Autowired
    private WebTestClient webTestClient;

    private static SecurityMockServerConfigurers.JwtMutator user(String role, boolean emailVerified) {
        return mockJwt()
                .jwt(jwt -> jwt.subject("auth0|abc").claim(EMAIL_VERIFIED, emailVerified))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    // ---------- /api/v1/customers/signup ----------

    @Test
    void signup_withoutToken_isAllowed() {
        webTestClient.post().uri("/api/v1/customers/signup")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    // ---------- /api/v1/customers/me ----------

    @Test
    void customersMe_withoutToken_returns401() {
        webTestClient.get().uri("/api/v1/customers/me")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void customersMe_asBarber_returns403() {
        webTestClient.mutateWith(user("BARBER", true))
                .get().uri("/api/v1/customers/me")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void customersMe_asCustomer_isAllowed() {
        webTestClient.mutateWith(user("CUSTOMER", false))
                .post().uri("/api/v1/customers/me")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    // ---------- booking needs a verified email ----------

    @Test
    void holdSlot_asCustomerWithUnverifiedEmail_returns403() {
        webTestClient.mutateWith(user("CUSTOMER", false))
                .post().uri("/api/v1/appointments/holds")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void confirmBooking_asCustomerWithUnverifiedEmail_returns403() {
        webTestClient.mutateWith(user("CUSTOMER", false))
                .post().uri("/api/v1/appointments")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void holdSlot_asCustomerWithVerifiedEmail_isAllowed() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .post().uri("/api/v1/appointments/holds")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void holdSlot_asBarberWithVerifiedEmail_returns403() {
        webTestClient.mutateWith(user("BARBER", true))
                .post().uri("/api/v1/appointments/holds")
                .exchange()
                .expectStatus().isForbidden();
    }
}
