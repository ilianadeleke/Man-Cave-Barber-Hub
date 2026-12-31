package com.mancave.barberhub.appointments.domainclientlayer;

import com.mancave.barberhub.appointments.domainclientlayer.BarberContactClient.BarberContact;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class BarberContactClientTest {

    private static final UUID SAM = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final String PATH = "/internal/barbers/" + SAM + "/contact";

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<HttpExchange> lastRequest = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void answer(int status, String body) {
        server.createContext(PATH, exchange -> {
            lastRequest.set(exchange);
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
    }

    @Test
    void findContact_sendsTheKeyAndReadsTheEmail() {
        answer(200, """
                {"barberId": "%s", "firstName": "Sam", "email": "sam@example.com"}
                """.formatted(SAM));

        assertThat(new BarberContactClient(baseUrl, "secret").findContact(SAM))
                .contains(new BarberContact(SAM, "Sam", "sam@example.com"));
        assertThat(lastRequest.get().getRequestHeaders().getFirst("X-Shop02-Key")).isEqualTo("secret");
    }

    @Test
    void findContact_withoutAnEmail_isEmpty() {
        answer(200, """
                {"barberId": "%s", "firstName": "Sam", "email": " "}
                """.formatted(SAM));

        assertThat(new BarberContactClient(baseUrl, "secret").findContact(SAM)).isEmpty();
    }

    @Test
    void findContact_whenBarbersServiceRefuses_isEmpty() {
        answer(403, "");

        assertThat(new BarberContactClient(baseUrl, "secret").findContact(SAM)).isEmpty();
    }

    @Test
    void findContact_withoutAKey_doesNotCallBarbersService() {
        answer(200, "{}");

        assertThat(new BarberContactClient(baseUrl, "").findContact(SAM)).isEmpty();
        assertThat(lastRequest.get()).isNull();
    }
}
