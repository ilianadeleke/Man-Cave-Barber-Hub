package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestContextGlobalFilterTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final RequestContextGlobalFilter filter = new RequestContextGlobalFilter();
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

        assertThat(forwardedHeader("X-Request-Id")).isEqualTo(REQUEST_ID);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
    }

    @Test
    void makesARequestIdWhenMissingOrUnsafe() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/services").header("X-Request-Id", "bad id\nFAKE LINE"));

        filter.filter(exchange, chain).block();

        assertThat(forwardedHeader("X-Request-Id")).matches("[0-9a-f-]{36}");
    }

    @Test
    void forwardsTheUserFromTheToken() {
        Principal user = () -> "auth0|abc123";
        ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/services"))
                .mutate().principal(Mono.just(user)).build();

        filter.filter(exchange, chain).block();

        assertThat(forwardedHeader("X-User-Id")).isEqualTo("auth0|abc123");
    }

    @Test
    void replacesAUserIdSentByTheClient() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/services").header("X-User-Id", "auth0|someone-else"));

        filter.filter(exchange, chain).block();

        assertThat(forwardedHeader("X-User-Id")).isEqualTo("anonymous");
    }

    private String forwardedHeader(String name) {
        return forwarded.get().getRequest().getHeaders().getFirst(name);
    }
}
