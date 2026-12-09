package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdGlobalFilterTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final RequestIdGlobalFilter filter = new RequestIdGlobalFilter();
    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = exchange -> {
        forwarded.set(exchange);
        return Mono.empty();
    };

    @Test
    void keepsTheFrontendRequestIdAndReturnsIt() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/services").header("X-Request-Id", REQUEST_ID));

        filter.filter(exchange, chain).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
    }

    @Test
    void makesARequestIdWhenMissing() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/services"));

        filter.filter(exchange, chain).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Request-Id")).matches("[0-9a-f-]{36}");
    }

    @Test
    void replacesAnUnsafeRequestId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/services").header("X-Request-Id", "bad id\nFAKE LINE"));

        filter.filter(exchange, chain).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Request-Id")).matches("[0-9a-f-]{36}");
    }
}
