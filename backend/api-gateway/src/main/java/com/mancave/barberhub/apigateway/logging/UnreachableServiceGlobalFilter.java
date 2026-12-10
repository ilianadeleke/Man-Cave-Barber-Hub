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
                .onErrorMap(UnreachableServiceGlobalFilter::isUnreachable,
                        ex -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service unavailable", ex))
                .doOnError(ex -> logFailure(exchange, ex));
    }

    private static void logFailure(ServerWebExchange exchange, Throwable error) {
        int status = error instanceof ResponseStatusException statusException
                ? statusException.getStatusCode().value()
                : HttpStatus.INTERNAL_SERVER_ERROR.value();
        String reason = switch (status) {
            case 503 -> "service unreachable";
            case 504 -> "service did not answer in time";
            default -> "request to the service failed (" + error.getClass().getSimpleName() + ")";
        };
        String requestId = exchange.getRequest().getHeaders().getFirst(RequestIds.REQUEST_ID_HEADER);
        if (status == 503 || status == 504 || status < 500) {
            log.warn("{} on {} {}: {} [requestId={}]", status, exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), reason, requestId);
        } else {
            log.error("{} on {} {}: {} [requestId={}]", status, exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), reason, requestId);
        }
    }

    static boolean isUnreachable(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConnectException || cause instanceof UnknownHostException) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
