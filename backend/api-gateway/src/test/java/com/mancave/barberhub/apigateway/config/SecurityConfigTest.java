package com.mancave.barberhub.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import java.util.UUID;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.security.enabled=true",
                // Nothing listens here, so forwarding fails fast instead of hanging.
                "CUSTOMERS_SERVICE_URL=http://localhost:1",
                "BARBERS_SERVICE_URL=http://localhost:1",
                "APPOINTMENTS_SERVICE_URL=http://localhost:1",
                "CATALOG_SERVICE_URL=http://localhost:1",
                "BILLING_SERVICE_URL=http://localhost:1",
                "BARBERS_SERVICE_URL=http://localhost:1"
        })
// Forwarding to a closed port is slow on Windows (~2 s per retry), so allow more than the 5 s default.
@AutoConfigureWebTestClient(timeout = "30s")
class SecurityConfigTest {

    private static final String EMAIL_VERIFIED = "https://mancave-barberhub/email_verified";

    @Autowired
    private WebTestClient webTestClient;

    private static SecurityMockServerConfigurers.JwtMutator user(String role, boolean emailVerified) {
        return mockJwt()
                .jwt(jwt -> jwt.subject("auth0|abc").claim(EMAIL_VERIFIED, emailVerified))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }


    @Test
    void signup_withoutToken_isAllowed() {
        webTestClient.post().uri("/api/v1/customers/signup")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }


    @Test
    void clientErrorReport_withoutToken_isAllowed() {
        webTestClient.post().uri("/api/v1/client-errors")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"message\":\"test crash\",\"url\":\"/\"}")
                .exchange()
                .expectStatus().isAccepted();
    }

    @Test
    void unauthorized_stillHasTheRequestId() {
        webTestClient.get().uri("/api/v1/customers/me")
                .header("X-Request-Id", "test-401")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("X-Request-Id", "test-401");
    }

    @Test
    void customersMe_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/customers/me")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void customersMe_asBarber_isForbidden() {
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


    @Test
    void holdSlot_withUnverifiedEmail_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", false))
                .post().uri("/api/v1/appointments/holds")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void confirmBooking_withUnverifiedEmail_isForbidden() {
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
    void holdSlot_asBarberWithVerifiedEmail_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true))
                .post().uri("/api/v1/appointments/holds")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void billingSettings_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/invoices/settings")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void billingSettings_asBarber_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true))
                .put().uri("/api/v1/invoices/settings")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void billingSettings_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .get().uri("/api/v1/invoices/settings")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void billingSettings_asAdmin_isAllowed() {
        webTestClient.mutateWith(user("ADMIN", true))
                .put().uri("/api/v1/invoices/settings")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void invoiceDelivery_isForCustomersOnly() {
        String url = "/api/v1/invoices/appointments/" + UUID.randomUUID();

        webTestClient.get().uri(url).exchange().expectStatus().isUnauthorized();
        webTestClient.mutateWith(user("BARBER", true)).get().uri(url).exchange().expectStatus().isForbidden();
        webTestClient.mutateWith(user("CUSTOMER", true)).get().uri(url).exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void invoiceSearchAndResend_areForAdminsOnly() {
        String resend = "/api/v1/invoices/" + UUID.randomUUID() + "/resend";

        webTestClient.get().uri("/api/v1/invoices").exchange().expectStatus().isUnauthorized();
        webTestClient.post().uri(resend).exchange().expectStatus().isUnauthorized();
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            WebTestClient client = webTestClient.mutateWith(user(role, true));
            client.get().uri("/api/v1/invoices").exchange().expectStatus().isForbidden();
            client.post().uri(resend).exchange().expectStatus().isForbidden();
        }
        WebTestClient admin = webTestClient.mutateWith(user("ADMIN", true));
        admin.get().uri("/api/v1/invoices").exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403, 404));
        admin.post().uri(resend).exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403, 404));
    }

    @Test
    void taxRates_withoutToken_isAllowed() {
        webTestClient.get().uri("/api/v1/invoices/tax-rates")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void shopInfo_withoutToken_isAllowed() {
        webTestClient.get().uri("/api/v1/invoices/shop-info")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void shopInfo_cannotBeChanged() {
        webTestClient.mutateWith(user("ADMIN", true))
                .put().uri("/api/v1/invoices/shop-info")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void listServices_withoutToken_isAllowed() {
        webTestClient.get().uri("/api/v1/services")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void getOneService_withoutToken_isAllowed() {
        webTestClient.get().uri("/api/v1/services/" + UUID.randomUUID())
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void listAllServices_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/services/all")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void listAllServices_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .get().uri("/api/v1/services/all")
                .exchange()
                .expectStatus().isForbidden();
    }
    @Test
    void rewardSettings_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/rewards/earning-rule")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rewardSettings_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .get().uri("/api/v1/rewards/all")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void addReward_asBarber_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true))
                .post().uri("/api/v1/rewards")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void saveEarningRule_asAdmin_isAllowed() {
        webTestClient.mutateWith(user("ADMIN", true))
                .put().uri("/api/v1/rewards/earning-rule")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void addService_asBarber_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true))
                .post().uri("/api/v1/services")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void addService_asAdmin_isAllowed() {
        webTestClient.mutateWith(user("ADMIN", true))
                .post().uri("/api/v1/services")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void deactivateService_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .delete().uri("/api/v1/services/" + UUID.randomUUID())
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void employeeCreation_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true)).post().uri("/api/v1/barbers")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void privateEmployeeList_asBarber_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true)).get().uri("/api/v1/barbers")
                .exchange().expectStatus().isForbidden();
    }


    @Test
    void myAvailability_asBarber_isRouted() {
        for (String path : new String[]{"/api/v1/barbers/me/availability", "/api/v1/barbers/me/time-off"}) {
            webTestClient.mutateWith(user("BARBER", true)).get().uri(path)
                    .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
        }
        webTestClient.mutateWith(user("BARBER", true)).post().uri("/api/v1/barbers/me/time-off")
                .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void myAvailability_asCustomerOrAdmin_isForbidden() {
        for (String role : new String[]{"CUSTOMER", "ADMIN"}) {
            webTestClient.mutateWith(user(role, true)).put().uri("/api/v1/barbers/me/availability")
                    .exchange().expectStatus().isForbidden();
        }
    }

    @Test
    void myAvailability_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/barbers/me/availability").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void barberAvailabilityRead_asAnyRole_isRouted() {
        for (String role : new String[]{"CUSTOMER", "BARBER", "ADMIN"}) {
            webTestClient.mutateWith(user(role, true)).get()
                    .uri("/api/v1/barbers/" + UUID.randomUUID() + "/availability")
                    .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
        }
    }

    @Test
    void otherBarbersAvailabilityWrites_asBarber_areForbidden() {
        String barber = "/api/v1/barbers/" + UUID.randomUUID();
        webTestClient.mutateWith(user("BARBER", true)).put().uri(barber + "/availability")
                .exchange().expectStatus().isForbidden();
        webTestClient.mutateWith(user("BARBER", true)).post().uri(barber + "/time-off")
                .exchange().expectStatus().isForbidden();
        webTestClient.mutateWith(user("BARBER", true)).delete().uri(barber + "/time-off/" + UUID.randomUUID())
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void otherBarbersAvailabilityWrites_asAdmin_areRouted() {
        String barber = "/api/v1/barbers/" + UUID.randomUUID();
        webTestClient.mutateWith(user("ADMIN", true)).put().uri(barber + "/availability")
                .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
        webTestClient.mutateWith(user("ADMIN", true)).delete().uri(barber + "/time-off/" + UUID.randomUUID())
                .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }
    @Test
    void weekOfSlots_asCustomer_isRouted_andForbiddenToStaff() {
        String uri = "/api/v1/appointments/slots/week?serviceId=" + UUID.randomUUID() + "&from=2099-01-05";
        webTestClient.get().uri(uri).exchange().expectStatus().isUnauthorized();
        webTestClient.mutateWith(user("BARBER", true)).get().uri(uri).exchange().expectStatus().isForbidden();
        webTestClient.mutateWith(user("CUSTOMER", false)).get().uri(uri).exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void confirmBooking_asCustomerWithVerifiedEmail_isRouted() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .post().uri("/api/v1/appointments")
                .exchange()
                .expectStatus().isEqualTo(503);
    }

    @Test
    void readAppointment_asCustomer_isRouted_andForbiddenToStaff() {
        String uri = "/api/v1/appointments/" + UUID.randomUUID();
        webTestClient.get().uri(uri).exchange().expectStatus().isUnauthorized();
        webTestClient.mutateWith(user("BARBER", true)).get().uri(uri).exchange().expectStatus().isForbidden();
        webTestClient.mutateWith(user("CUSTOMER", true)).get().uri(uri).exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void freeSlots_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/appointments/slots?serviceId=" + UUID.randomUUID() + "&date=2099-01-05")
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void freeSlots_asBarberOrAdmin_isForbidden() {
        for (String role : new String[]{"BARBER", "ADMIN"}) {
            webTestClient.mutateWith(user(role, true)).get()
                    .uri("/api/v1/appointments/slots?serviceId=" + UUID.randomUUID() + "&date=2099-01-05")
                    .exchange().expectStatus().isForbidden();
        }
    }

    @Test
    void freeSlots_asCustomer_isRoutedEvenBeforeEmailVerification() {
        webTestClient.mutateWith(user("CUSTOMER", false)).get()
                .uri("/api/v1/appointments/slots?serviceId=" + UUID.randomUUID() + "&date=2099-01-05")
                .exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void shopHoursRead_isPublicAndRouted() {
        webTestClient.get().uri("/api/v1/shop-hours").exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void shopHoursWrites_requireAdmin() {
        var methods = new org.springframework.http.HttpMethod[] {
                org.springframework.http.HttpMethod.PUT, org.springframework.http.HttpMethod.POST,
                org.springframework.http.HttpMethod.DELETE};
        var paths = new String[] {"/api/v1/shop-hours", "/api/v1/shop-hours/closed-dates",
                "/api/v1/shop-hours/closed-dates/2099-01-01"};
        for (int i = 0; i < methods.length; i++) {
            webTestClient.method(methods[i]).uri(paths[i]).exchange().expectStatus().isUnauthorized();
            for (String role : new String[]{"CUSTOMER", "BARBER"}) {
                webTestClient.mutateWith(user(role, true)).method(methods[i]).uri(paths[i])
                        .exchange().expectStatus().isForbidden();
            }
            webTestClient.mutateWith(user("ADMIN", true)).method(methods[i]).uri(paths[i])
                    .exchange().expectStatus().isEqualTo(503);
        }
    }
    @Test
    void employeeUpdateRequiresAdminAndIsRouted() {
        String path = "/api/v1/barbers/" + UUID.randomUUID();
        webTestClient.put().uri(path).exchange().expectStatus().isUnauthorized();
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            webTestClient.mutateWith(user(role, true)).put().uri(path)
                    .exchange().expectStatus().isForbidden();
        }
        webTestClient.mutateWith(user("ADMIN", true)).put().uri(path)
                .exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void employeeDeactivationAndPreviewRequireAdminAndAreRouted() {
        String path = "/api/v1/barbers/" + UUID.randomUUID();
        String preview = path + "/deactivation-preview";
        webTestClient.delete().uri(path).exchange().expectStatus().isUnauthorized();
        webTestClient.get().uri(preview).exchange().expectStatus().isUnauthorized();
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            webTestClient.mutateWith(user(role, true)).delete().uri(path)
                    .exchange().expectStatus().isForbidden();
            webTestClient.mutateWith(user(role, true)).get().uri(preview)
                    .exchange().expectStatus().isForbidden();
        }
        webTestClient.mutateWith(user("ADMIN", true)).delete().uri(path)
                .exchange().expectStatus().isEqualTo(503);
        webTestClient.mutateWith(user("ADMIN", true)).get().uri(preview)
                .exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void activeBarbers_withoutToken_isAllowed() {
        webTestClient.get().uri("/api/v1/barbers/active?serviceId=37b8f97a-0000-4000-8000-000000000001")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void allBarbers_withoutToken_isStillRefused() {
        webTestClient.get().uri("/api/v1/barbers").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void customerList_asAdmin_isRouted() {
        for (String path : new String[]{"/api/v1/customers", "/api/v1/customers/" + UUID.randomUUID()}) {
            webTestClient.mutateWith(user("ADMIN", true)).get().uri(path)
                    .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
        }
    }

    @Test
    void customerList_asCustomerOrBarber_isForbidden() {
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            for (String path : new String[]{"/api/v1/customers", "/api/v1/customers/" + UUID.randomUUID()}) {
                webTestClient.mutateWith(user(role, true)).get().uri(path)
                        .exchange().expectStatus().isForbidden();
            }
        }
    }

    @Test
    void customerList_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/customers/" + UUID.randomUUID()).exchange().expectStatus().isUnauthorized();
    }

    @Test
    void customersMe_asAdmin_isForbidden() {
        webTestClient.mutateWith(user("ADMIN", true)).get().uri("/api/v1/customers/me")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void pathWithoutARoleRule_isRefusedForEveryRole() {
        for (String role : new String[]{"CUSTOMER", "BARBER", "ADMIN"}) {
            webTestClient.mutateWith(user(role, true)).get().uri("/api/v1/reviews")
                    .exchange().expectStatus().isForbidden();
        }
        webTestClient.get().uri("/api/v1/reviews").exchange().expectStatus().isUnauthorized();
    }


    @Test
    void photoChangesRequireAdminAtGateway() {
        String path = "/api/v1/barbers/" + UUID.randomUUID() + "/photo";
        webTestClient.put().uri(path).exchange().expectStatus().isUnauthorized();
        webTestClient.delete().uri(path).exchange().expectStatus().isUnauthorized();
        for (String role : new String[]{"CUSTOMER", "BARBER"}) {
            webTestClient.mutateWith(user(role, true)).put().uri(path)
                    .exchange().expectStatus().isForbidden();
            webTestClient.mutateWith(user(role, true)).delete().uri(path)
                    .exchange().expectStatus().isForbidden();
        }
        webTestClient.mutateWith(user("ADMIN", true)).put().uri(path)
                .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
        webTestClient.mutateWith(user("ADMIN", true)).delete().uri(path)
                .exchange().expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }
    @Test
    void cancellationPolicy_asAdmin_isAllowed() {
        webTestClient.mutateWith(user("ADMIN", true))
                .put().uri("/api/v1/shop-hours/cancellation-policy")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void cancellationPolicy_asCustomer_isForbidden() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .get().uri("/api/v1/shop-hours/cancellation-policy")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void myAppointments_asCustomer_isAllowed() {
        webTestClient.mutateWith(user("CUSTOMER", true))
                .get().uri("/api/v1/appointments/mine")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void cancelAppointment_withUnverifiedEmail_isAllowed() {
        webTestClient.mutateWith(user("CUSTOMER", false))
                .post().uri("/api/v1/appointments/7f1c2d3e-0000-4000-8000-000000000001/cancel")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void cancelAppointment_asBarber_isForbidden() {
        webTestClient.mutateWith(user("BARBER", true))
                .post().uri("/api/v1/appointments/7f1c2d3e-0000-4000-8000-000000000001/cancel")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void myAppointments_withoutToken_isUnauthorized() {
        webTestClient.get().uri("/api/v1/appointments/mine")
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
