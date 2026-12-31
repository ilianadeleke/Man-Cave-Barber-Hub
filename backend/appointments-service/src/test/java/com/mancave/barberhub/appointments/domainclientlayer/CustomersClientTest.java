package com.mancave.barberhub.appointments.domainclientlayer;

import com.sun.net.httpserver.HttpServer;
import com.mancave.barberhub.appointments.domainclientlayer.CustomersClient.Profile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CustomersClientTest {

    private HttpServer server;
    private CustomersClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/customers/me", exchange -> {
            boolean known = "auth0|customer".equals(exchange.getRequestHeaders().getFirst("X-User-Sub"));
            byte[] body = (known
                    ? "{\"firstName\": \"Alex\", \"lastName\": \"Martin\", \"email\": \"alex@example.com\", \"phoneNumber\": \"1\"}"
                    : "{}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(known ? 200 : 404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new CustomersClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void findProfile_readsTheCustomersName() {
        assertThat(client.findProfile("auth0|customer"))
                .contains(new Profile("Alex", "Martin", "alex@example.com"))
                .get().extracting(Profile::fullName).isEqualTo("Alex Martin");
    }

    @Test
    void findProfile_withoutAProfile_isEmpty() {
        assertThat(client.findProfile("auth0|other")).isEmpty();
    }

    @Test
    void findProfile_whenCustomersServiceIsDown_isEmpty() {
        server.stop(0);

        assertThat(client.findProfile("auth0|customer")).isEmpty();
    }
}
