package com.mancave.barberhub.appointments.domainclientlayer;

import com.mancave.barberhub.appointments.domainclientlayer.CatalogClient.CatalogService;
import com.mancave.barberhub.appointments.utils.exceptions.DependencyUnavailableException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogClientTest {

    private static final UUID HAIRCUT = UUID.fromString("11111111-1111-4111-8111-111111111111");

    private HttpServer server;
    private CatalogClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        client = new CatalogClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void service(int status, String body) {
        server.createContext("/api/v1/services/" + HAIRCUT, exchange -> reply(exchange, status, body));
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
    void getService_readsTheNameAndDuration() {
        service(200, """
                {"serviceId": "%s", "name": "Haircut", "description": "", "category": "HAIRCUT",
                 "durationMinutes": 45, "price": 35.00, "active": true, "badge": null, "priceFrom": false}
                """.formatted(HAIRCUT));

        assertThat(client.getService(HAIRCUT)).isEqualTo(new CatalogService(HAIRCUT, "Haircut", 45, new BigDecimal("35.00")));
    }

    @Test
    void getService_unknownOrHidden_isNotFound() {
        service(404, "{\"message\": \"Service not found.\"}");

        assertThatThrownBy(() -> client.getService(HAIRCUT))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.slots.serviceNotFound");
    }

    @Test
    void getService_whenCatalogFails_isUnavailable() {
        service(500, "{}");

        assertThatThrownBy(() -> client.getService(HAIRCUT))
                .isInstanceOf(DependencyUnavailableException.class)
                .hasMessage("error.slots.unavailable");
    }

    @Test
    void getService_withoutAPrice_isUnavailable() {
        service(200, "{\"serviceId\": \"%s\", \"name\": \"Free?\", \"durationMinutes\": 30}".formatted(HAIRCUT));

        assertThatThrownBy(() -> client.getService(HAIRCUT)).isInstanceOf(DependencyUnavailableException.class);
    }

    @Test
    void getService_withoutADuration_isUnavailable() {
        service(200, "{\"serviceId\": \"%s\", \"name\": \"Broken\"}".formatted(HAIRCUT));

        assertThatThrownBy(() -> client.getService(HAIRCUT)).isInstanceOf(DependencyUnavailableException.class);
    }
}
