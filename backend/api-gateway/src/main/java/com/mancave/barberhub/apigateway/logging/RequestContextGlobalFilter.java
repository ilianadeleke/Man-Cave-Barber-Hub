package com.mancave.barberhub.apigateway.logging;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;

/**
 * For every request routed to a service:
 * <ul>
 *   <li>keeps the X-Request-Id the frontend sent (or makes one) and returns it in the response,</li>
 *   <li>replaces X-User-Id with the user from the validated Auth0 token ("anonymous" when there is none),
 *       so a client can never pretend to be someone else in the logs.</li>
 * </ul>
 * The services put both values on their log lines (RequestIdLoggingFilter in each service).
 */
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
