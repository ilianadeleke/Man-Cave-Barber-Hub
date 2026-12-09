package com.mancave.barberhub.apigateway.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;

@Component
public class UnreachableServiceGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(UnreachableServiceGlobalFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange)
                .onErrorMap(UnreachableServiceGlobalFilter::isUnreachable, ex -> {
                    log.warn("503 on {} {}: service unreachable [requestId={}]", exchange.getRequest().getMethod(),
                            exchange.getRequest().getPath(),
                            exchange.getRequest().getHeaders().getFirst(RequestIds.REQUEST_ID_HEADER));
                    return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service unavailable", ex);
                })
                .doOnError(UnreachableServiceGlobalFilter::isTimeout, ex ->
                        log.warn("504 on {} {}: service did not answer in time [requestId={}]",
                                exchange.getRequest().getMethod(), exchange.getRequest().getPath(),
                                exchange.getRequest().getHeaders().getFirst(RequestIds.REQUEST_ID_HEADER)));
    }

    static boolean isUnreachable(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConnectException || cause instanceof UnknownHostException) {
                return true;
            }
        }
        return false;
    }

    static boolean isTimeout(Throwable error) {
        return error instanceof ResponseStatusException statusException
                && statusException.getStatusCode().value() == HttpStatus.GATEWAY_TIMEOUT.value();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
