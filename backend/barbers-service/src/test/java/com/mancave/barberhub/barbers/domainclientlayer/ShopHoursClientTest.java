package com.mancave.barberhub.barbers.domainclientlayer;

import com.mancave.barberhub.barbers.domainclientlayer.ShopHoursClient.ShopDay;
import com.mancave.barberhub.barbers.utils.exceptions.ShopHoursUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShopHoursClientTest {

    private HttpServer server;
    private ShopHoursClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        client = new ShopHoursClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void shopHours(int status, String body) {
        server.createContext("/api/v1/shop-hours", exchange -> reply(exchange, status, body));
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        try {
            if (body == null) {
                exchange.sendResponseHeaders(status, -1);
            } else {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        } finally {
            exchange.close();
        }
    }

    @Test
    void getWeeklyHours_readsTheShopSchedule() {
        shopHours(200, """
                {"weeklyHours": [
                  {"dayOfWeek": 1, "openTime": "10:00:00", "closeTime": "19:00:00", "closed": false},
                  {"dayOfWeek": 7, "openTime": null, "closeTime": null, "closed": true}
                ], "closedDates": [{"closedDate": "2026-12-25", "reason": null}]}
                """);

        assertThat(client.getWeeklyHours()).containsExactly(
                new ShopDay(1, LocalTime.of(10, 0), LocalTime.of(19, 0), false),
                new ShopDay(7, null, null, true));
    }

    @Test
    void getWeeklyHours_withoutWeeklyHours_isUnavailable() {
        shopHours(200, "{}");

        assertThatThrownBy(client::getWeeklyHours)
                .isInstanceOf(ShopHoursUnavailableException.class)
                .hasMessage("error.availability.shopHoursUnavailable");
    }

    @Test
    void getWeeklyHours_withEmptyBody_isUnavailable() {
        shopHours(200, null);

        assertThatThrownBy(client::getWeeklyHours).isInstanceOf(ShopHoursUnavailableException.class);
    }

    @Test
    void getWeeklyHours_whenTheServiceFails_isUnavailable() {
        shopHours(500, "{\"message\":\"boom\"}");

        assertThatThrownBy(client::getWeeklyHours).isInstanceOf(ShopHoursUnavailableException.class);
    }

    @Test
    void getWeeklyHours_whenTheServiceIsDown_isUnavailable() {
        ShopHoursClient unreachable = new ShopHoursClient("http://127.0.0.1:1");

        assertThatThrownBy(unreachable::getWeeklyHours).isInstanceOf(ShopHoursUnavailableException.class);
    }
}
