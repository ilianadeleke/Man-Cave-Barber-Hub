package com.mancave.barberhub.appointments.domainclientlayer;

import com.sun.net.httpserver.HttpServer;
import com.mancave.barberhub.appointments.domainclientlayer.BillingClient.InvoiceRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillingClientTest {

    private static final InvoiceRequest REQUEST = new InvoiceRequest(UUID.randomUUID(), "auth0|customer",
            "Alex Martin", "alex@example.com", LocalDate.of(2099, 1, 5), LocalTime.of(10, 30), 30, "Sam Fade",
            "Haircut", new BigDecimal("35.00"));

    private final AtomicReference<String> received = new AtomicReference<>();
    private HttpServer server;
    private BillingClient client;
    private int status = 201;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/invoices", exchange -> {
            received.set(exchange.getRequestHeaders().getFirst("X-Shop02-Key") + " "
                    + exchange.getRequestHeaders().getFirst("Accept-Language") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        client = new BillingClient("http://127.0.0.1:" + server.getAddress().getPort(), "secret");
        LocaleContextHolder.setLocale(Locale.FRENCH);
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
        server.stop(0);
    }

    @Test
    void createInvoice_sendsTheKeyTheLanguageAndTheAppointment() {
        client.createInvoice(REQUEST);

        assertThat(received.get()).startsWith("secret fr ")
                .contains("\"date\":\"2099-01-05\"", "\"startTime\":\"10:30:00\"", "\"price\":35.00");
    }

    @Test
    void createInvoice_whenBillingRefuses_throws() {
        status = 503;

        assertThatThrownBy(() -> client.createInvoice(REQUEST)).isInstanceOf(RestClientException.class);
    }
}
