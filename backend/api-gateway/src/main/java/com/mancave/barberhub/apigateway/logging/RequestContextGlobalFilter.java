package com.mancave.barberhub.apigateway.logging;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;

@Component
public class RequestContextGlobalFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = RequestIds.safeOrNew(exchange.getRequest().getHeaders().getFirst(RequestIds.REQUEST_ID_HEADER));
        exchange.getResponse().getHeaders().set(RequestIds.REQUEST_ID_HEADER, requestId);

        return exchange.getPrincipal()
                .map(Principal::getName)
                .filter(RequestIds::isSafe)
                .defaultIfEmpty(RequestIds.ANONYMOUS)
                .flatMap(userId -> {
                    ServerHttpRequest request = exchange.getRequest().mutate()
                            .headers(headers -> {
                                headers.set(RequestIds.REQUEST_ID_HEADER, requestId);
                                headers.set(RequestIds.USER_ID_HEADER, userId);
                            })
                            .build();
                    return chain.filter(exchange.mutate().request(request).build());
                });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
