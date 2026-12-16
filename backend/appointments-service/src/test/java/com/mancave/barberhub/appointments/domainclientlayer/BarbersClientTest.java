package com.mancave.barberhub.appointments.domainclientlayer;

import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.Barber;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.TimeOff;
import com.mancave.barberhub.appointments.domainclientlayer.BarbersClient.WorkingDay;
import com.mancave.barberhub.appointments.utils.exceptions.DependencyUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BarbersClientTest {

    private static final UUID SERVICE = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID SAM = UUID.fromString("22222222-2222-4222-8222-222222222222");

    private HttpServer server;
    private BarbersClient client;
    private final AtomicReference<HttpExchange> lastRequest = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        client = new BarbersClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void answer(String path, int status, String body) {
        server.createContext(path, exchange -> {
            lastRequest.set(exchange);
            reply(exchange, status, body);
        });
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        } finally {
            exchange.close();
        }
    }

    @Test
    void getActiveBarbers_asksForTheServiceAndReadsTheNames() {
        answer("/api/v1/barbers/active", 200, """
                [{"barberId": "%s", "firstName": "Sam", "lastName": "Fade", "bio": null,
                  "profilePhotoUrl": null, "serviceIds": ["%s"]}]
                """.formatted(SAM, SERVICE));

        assertThat(client.getActiveBarbers(SERVICE)).containsExactly(new Barber(SAM, "Sam", "Fade"));
        assertThat(lastRequest.get().getRequestURI().getQuery()).isEqualTo("serviceId=" + SERVICE);
        assertThat(new Barber(SAM, "Sam", "Fade").fullName()).isEqualTo("Sam Fade");
    }

    @Test
    void getActiveBarbers_whenBarbersServiceFails_isUnavailable() {
        answer("/api/v1/barbers/active", 500, "{}");

        assertThatThrownBy(() -> client.getActiveBarbers(SERVICE))
                .isInstanceOf(DependencyUnavailableException.class)
                .hasMessage("error.slots.unavailable");
    }

    @Test
    void getAvailability_passesTheCustomersTokenAndReadsHoursAndTimeOff() {
        answer("/api/v1/barbers/" + SAM + "/availability", 200, """
                {"barberId": "%s",
                 "weeklyHours": [
                   {"dayOfWeek": 1, "working": true, "startTime": "10:00", "endTime": "18:00:00",
                    "breakStart": "12:00", "breakEnd": "12:30"},
                   {"dayOfWeek": 2, "working": false, "startTime": null, "endTime": null,
                    "breakStart": null, "breakEnd": null}],
                 "timeOff": [{"timeOffId": "%s", "startDate": "2027-01-04", "endDate": "2027-01-04",
                   "fullDay": false, "startTime": "14:00", "endTime": "15:00", "reason": null}]}
                """.formatted(SAM, UUID.randomUUID()));

        var availability = client.getAvailability(SAM, "Bearer customer-token");

        assertThat(lastRequest.get().getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer customer-token");
        assertThat(availability.weeklyHours()).first().isEqualTo(new WorkingDay(1, true, LocalTime.of(10, 0),
                LocalTime.of(18, 0), LocalTime.of(12, 0), LocalTime.of(12, 30)));
        TimeOff timeOff = availability.timeOffOrEmpty().getFirst();
        assertThat(timeOff.covers(LocalDate.of(2027, 1, 4))).isTrue();
        assertThat(timeOff.covers(LocalDate.of(2027, 1, 5))).isFalse();
    }

    @Test
    void getAvailability_withoutTimeOffList_givesAnEmptyList() {
        answer("/api/v1/barbers/" + SAM + "/availability", 200, """
                {"barberId": "%s", "weeklyHours": []}
                """.formatted(SAM));

        assertThat(client.getAvailability(SAM, null).timeOffOrEmpty()).isEmpty();
        assertThat(lastRequest.get().getRequestHeaders().containsKey("Authorization")).isFalse();
    }

    @Test
    void getAvailability_whenTheTokenIsRefused_isUnavailable() {
        answer("/api/v1/barbers/" + SAM + "/availability", 401, "{}");

        assertThatThrownBy(() -> client.getAvailability(SAM, "Bearer expired"))
                .isInstanceOf(DependencyUnavailableException.class);
    }

    @Test
    void getAvailability_whenBarbersServiceIsDown_isUnavailable() {
        BarbersClient nobodyListening = new BarbersClient("http://127.0.0.1:1");

        assertThatThrownBy(() -> nobodyListening.getAvailability(SAM, null))
                .isInstanceOf(DependencyUnavailableException.class);
    }
}
