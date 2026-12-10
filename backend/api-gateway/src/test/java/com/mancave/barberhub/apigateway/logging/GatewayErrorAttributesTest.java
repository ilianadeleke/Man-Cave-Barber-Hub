package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayErrorAttributesTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final GatewayErrorAttributes errorAttributes = new GatewayErrorAttributes();

    private Map<String, Object> attributesFor(MockServerWebExchange exchange) {
        errorAttributes.storeErrorInformation(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE), exchange);
        ServerRequest request = ServerRequest.create(exchange, HandlerStrategies.withDefaults().messageReaders());
        return errorAttributes.getErrorAttributes(request, ErrorAttributeOptions.defaults());
    }

    @Test
    void usesOurRequestIdInsteadOfSpringsInternalOne() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/services"));
        exchange.getAttributes().put(RequestIds.REQUEST_ID_ATTRIBUTE, REQUEST_ID);

        Map<String, Object> attributes = attributesFor(exchange);

        assertThat(attributes).containsEntry("requestId", REQUEST_ID).containsEntry("status", 503);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo(REQUEST_ID);
    }

    @Test
    void keepsSpringsDefaultsWhenThereIsNoRequestId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/services"));

        Map<String, Object> attributes = attributesFor(exchange);

        assertThat(attributes).containsKey("requestId").containsEntry("status", 503);
    }
}
