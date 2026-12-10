package com.mancave.barberhub.apigateway.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestIdWebFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String requestId = RequestIds.safeOrNew(exchange.getRequest().getHeaders().getFirst(RequestIds.REQUEST_ID_HEADER));
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> headers.set(RequestIds.REQUEST_ID_HEADER, requestId))
                .build();
        ServerWebExchange withRequestId = exchange.mutate().request(request).build();
        withRequestId.getAttributes().put(RequestIds.REQUEST_ID_ATTRIBUTE, requestId);

        withRequestId.getResponse().getHeaders().set(RequestIds.REQUEST_ID_HEADER, requestId);
        withRequestId.getResponse().beforeCommit(() -> {
            logGatewayError(withRequestId, requestId);
            return Mono.empty();
        });
        return chain.filter(withRequestId);
    }

    private static void logGatewayError(ServerWebExchange exchange, String requestId) {
        HttpStatusCode status = exchange.getResponse().getStatusCode();
        boolean routedToAService = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR) != null;
        if (status == null || !status.isError() || routedToAService) {
            return;
        }
        if (status.is5xxServerError()) {
            log.error("{} on {} {} at the gateway [requestId={}]", status.value(), exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), requestId);
        } else {
            log.warn("{} on {} {} at the gateway [requestId={}]", status.value(), exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), requestId);
        }
    }
}
