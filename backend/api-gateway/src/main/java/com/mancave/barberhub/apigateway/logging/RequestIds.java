package com.mancave.barberhub.apigateway.logging;

import java.util.UUID;
import java.util.regex.Pattern;

/** Header names and checks for the request ID and user ID the gateway forwards to every service. */
public final class RequestIds {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String ANONYMOUS = "anonymous";

    // Letters, digits and the separators used in UUIDs and Auth0 IDs ("auth0|abc", "google-oauth2|123").
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._@|:-]{1,128}");

    private RequestIds() {
    }

    /** Keeps the ID the frontend sent if it is safe to log, otherwise makes a new one. */
    public static String safeOrNew(String requestId) {
        return isSafe(requestId) ? requestId : UUID.randomUUID().toString();
    }

    public static boolean isSafe(String value) {
        return value != null && SAFE_ID.matcher(value).matches();
    }
}
