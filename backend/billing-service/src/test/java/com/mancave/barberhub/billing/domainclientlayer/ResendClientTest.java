package com.mancave.barberhub.billing.domainclientlayer;

import com.sun.net.httpserver.HttpServer;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailMessage;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailNotSentException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResendClientTest {

    private static final EmailMessage MESSAGE = new EmailMessage("invoice-1", "Man \"Cave\"", null,
            "alex@example.com", "Subject", "<p>Hi</p>", "Hi", "INV-1000.pdf", "pdf".getBytes(StandardCharsets.UTF_8));

    private final AtomicReference<String> received = new AtomicReference<>("");
    private final AtomicBoolean hasLength = new AtomicBoolean();
    private HttpServer server;
    private String url;
    private int status = 200;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/emails", exchange -> {
            hasLength.set(exchange.getRequestHeaders().containsKey("Content-Length"));
            received.set(exchange.getRequestHeaders().getFirst("Authorization") + " "
                    + exchange.getRequestHeaders().getFirst("Idempotency-Key") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void send_postsTheEmailWithThePdf() {
        new ResendClient(url, "re_test", "shop@example.com").send(MESSAGE);

        assertThat(received.get()).startsWith("Bearer re_test invoice-1 ")
                .contains("\"from\":\"\\\"Man Cave\\\" <shop@example.com>\"", "\"to\":[\"alex@example.com\"]",
                        "\"filename\":\"INV-1000.pdf\"", "\"content\":\"cGRm\"")
                .doesNotContain("reply_to");
        assertThat(hasLength).isTrue();
    }

    @Test
    void send_whenResendRefuses_saysWhichStatus() {
        status = 403;
        ResendClient client = new ResendClient(url, "re_test", "shop@example.com");

        assertThatThrownBy(() -> client.send(MESSAGE)).isInstanceOf(EmailNotSentException.class)
                .hasMessage("Resend answered 403");
    }

    @Test
    void send_whenResendIsDown_isNotSent() {
        server.stop(0);
        ResendClient client = new ResendClient(url, "re_test", "shop@example.com");

        assertThatThrownBy(() -> client.send(MESSAGE)).isInstanceOf(EmailNotSentException.class)
                .hasMessage("Resend could not be reached");
    }

    @Test
    void send_withoutAnApiKey_sendsNothing() {
        ResendClient client = new ResendClient(url, "", "shop@example.com");

        assertThatThrownBy(() -> client.send(MESSAGE)).isInstanceOf(EmailNotSentException.class);
        assertThat(received.get()).isEmpty();
    }
}
