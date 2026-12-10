package com.mancave.barberhub.apigateway.logging;

import java.util.UUID;
import java.util.regex.Pattern;

public final class RequestIds {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String ANONYMOUS = "anonymous";
    public static final String REQUEST_ID_ATTRIBUTE = RequestIds.class.getName() + ".requestId";

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._@|:-]{1,128}");

    private RequestIds() {
    }

    public static String safeOrNew(String requestId) {
        return isSafe(requestId) ? requestId : UUID.randomUUID().toString();
    }

    public static boolean isSafe(String value) {
        return value != null && SAFE_ID.matcher(value).matches();
    }
}
