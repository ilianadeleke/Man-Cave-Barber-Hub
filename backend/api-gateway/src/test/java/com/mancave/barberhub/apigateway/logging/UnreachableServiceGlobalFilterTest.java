package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.ConnectException;
import java.net.UnknownHostException;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class UnreachableServiceGlobalFilterTest {

    private final UnreachableServiceGlobalFilter filter = new UnreachableServiceGlobalFilter();
    private final MockServerWebExchange exchange =
            MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/customers/me"));

    private void expect503(Throwable downstreamError) {
        GatewayFilterChain chain = ex -> Mono.error(downstreamError);

        StepVerifier.create(filter.filter(exchange, chain))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(ResponseStatusException.class);
                    assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                })
                .verify();
    }

    @Test
    void connectionRefused_becomes503() {
        expect503(new ConnectException("Connection refused"));
    }

    @Test
    void stoppedContainerName_becomes503() {
        expect503(new RuntimeException(new UnknownHostException("customers-service")));
    }

    @Test
    void timeouts_arePassedOnAndLogged(CapturedOutput output) {
        ResponseStatusException timeout = new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT);
        GatewayFilterChain chain = ex -> Mono.error(timeout);

        StepVerifier.create(filter.filter(exchange, chain))
                .expectErrorMatches(error -> error == timeout)
                .verify();
        assertThat(output.getOut()).contains("504 on GET /api/v1/customers/me");
    }

    @Test
    void otherErrors_arePassedOnAndLoggedWithTheRequestId(CapturedOutput output) {
        IllegalStateException bug = new IllegalStateException("bug");
        GatewayFilterChain chain = ex -> Mono.error(bug);
        MockServerWebExchange withId = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/customers/me").header("X-Request-Id", "req-500"));

        StepVerifier.create(filter.filter(withId, chain))
                .expectErrorMatches(error -> error == bug)
                .verify();
        assertThat(output.getOut())
                .contains("500 on GET /api/v1/customers/me: request to the service failed (IllegalStateException) [requestId=req-500]");
    }

    @Test
    void connectionRefused_isLoggedAs503(CapturedOutput output) {
        expect503(new ConnectException("Connection refused"));
        assertThat(output.getOut()).contains("503 on GET /api/v1/customers/me: service unreachable");
    }
}
