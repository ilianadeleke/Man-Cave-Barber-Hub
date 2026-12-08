package com.mancave.barberhub.apigateway.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;

/**
 * Receives unexpected errors from the browser (the frontend's GlobalErrorHandler) and writes them to the
 * gateway log with the time, the user and the request ID, so frontend crashes are logged on the server too.
 * Each field is cut to a fixed length and line breaks are removed so one report is always one log line.
 */
@RestController
@RequestMapping("/api/v1/client-errors")
public class ClientErrorController {

    private static final Logger log = LoggerFactory.getLogger(ClientErrorController.class);

    static final int MAX_MESSAGE = 500;
    static final int MAX_STACK = 4000;
    static final int MAX_URL = 300;

    public record ClientErrorReport(String message, String stack, String url) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<Void> report(@RequestBody ClientErrorReport report,
                             @RequestHeader(value = RequestIds.REQUEST_ID_HEADER, required = false) String requestId,
                             ServerWebExchange exchange) {
        String safeRequestId = RequestIds.safeOrNew(requestId);
        return exchange.getPrincipal()
                .map(Principal::getName)
                .filter(RequestIds::isSafe)
                .defaultIfEmpty(RequestIds.ANONYMOUS)
                .doOnNext(userId -> log.warn("Client error [requestId={} user={}] at {}: {} | stack: {}",
                        safeRequestId, userId,
                        clean(report.url(), MAX_URL),
                        clean(report.message(), MAX_MESSAGE),
                        clean(report.stack(), MAX_STACK)))
                .then();
    }

    static String clean(String value, int maxLength) {
        if (value == null) {
            return "-";
        }
        String oneLine = value.replaceAll("[\\r\\n\\t]+", " / ");
        return oneLine.length() > maxLength ? oneLine.substring(0, maxLength) + "…" : oneLine;
    }
}
