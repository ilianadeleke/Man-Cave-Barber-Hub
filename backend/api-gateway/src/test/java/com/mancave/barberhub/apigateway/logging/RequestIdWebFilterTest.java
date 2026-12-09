package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class RequestIdWebFilterTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final RequestIdWebFilter filter = new RequestIdWebFilter();
    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final WebFilterChain chain = exchange -> {
        forwarded.set(exchange);
        return Mono.empty();
    };

    private static WebFilterChain respondingWith(HttpStatus status, boolean routed) {
        return exchange -> {
            if (routed) {
                exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR,
                        Route.async().id("customers").uri("http://localhost:7001").predicate(e -> true).build());
            }
            exchange.getResponse().setStatusCode(status);
            return exchange.getResponse().setComplete();
        };
    }

    @Test
    void keepsTheFrontendRequestIdAndReturnsIt() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/services").header("X-Request-Id", REQUEST_ID));

        filter.filter(exchange, chain).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
        assertThat((String) exchange.getAttribute(RequestIds.REQUEST_ID_ATTRIBUTE)).isEqualTo(REQUEST_ID);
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

    @Test
    void logsErrorsMadeByTheGatewayItself(CapturedOutput output) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/customers/me").header("X-Request-Id", REQUEST_ID));

        filter.filter(exchange, respondingWith(HttpStatus.UNAUTHORIZED, false)).block();

        assertThat(output.getOut()).contains("401 on GET /api/v1/customers/me at the gateway [requestId=" + REQUEST_ID + "]");
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
    }

    @Test
    void leavesErrorsFromServicesToTheirOwnLogs(CapturedOutput output) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/customers/me").header("X-Request-Id", REQUEST_ID));

        filter.filter(exchange, respondingWith(HttpStatus.NOT_FOUND, true)).block();

        assertThat(output.getOut()).doesNotContain("at the gateway");
    }
}
