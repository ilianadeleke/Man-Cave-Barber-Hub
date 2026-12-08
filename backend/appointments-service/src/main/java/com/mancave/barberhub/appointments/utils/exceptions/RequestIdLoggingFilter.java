package com.mancave.barberhub.appointments.utils.exceptions;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Puts the request ID and the user ID (both set by the API gateway) on every log line of the request,
 * through the logging MDC, and returns the request ID in the X-Request-Id response header.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String REQUEST_ID_KEY = "requestId";
    public static final String USER_ID_KEY = "userId";
    public static final String ANONYMOUS = "anonymous";

    // Letters, digits and the separators used in UUIDs and Auth0 IDs ("auth0|abc", "google-oauth2|123").
    // Anything else is dropped so a client can't inject fake lines into the logs.
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._@|:-]{1,128}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = safeOrNull(request.getHeader(REQUEST_ID_HEADER));
        if (requestId == null) {
            requestId = UUID.randomUUID().toString();
        }
        String userId = safeOrNull(request.getHeader(USER_ID_HEADER));

        MDC.put(REQUEST_ID_KEY, requestId);
        MDC.put(USER_ID_KEY, userId == null ? ANONYMOUS : userId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(REQUEST_ID_KEY);
            MDC.remove(USER_ID_KEY);
        }
    }

    static String safeOrNull(String value) {
        return value != null && SAFE_ID.matcher(value).matches() ? value : null;
    }
}
