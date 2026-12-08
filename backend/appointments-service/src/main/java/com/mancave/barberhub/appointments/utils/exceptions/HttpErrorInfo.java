package com.mancave.barberhub.appointments.utils.exceptions;

import java.time.ZonedDateTime;
import java.util.Map;

/**
 * The error body every service returns (same format in every service).
 *
 * @param code        machine-readable error code from {@link ErrorCodes} (the frontend translates it)
 * @param message     English message for developers and logs, never shown to users as-is
 * @param fieldErrors field name to validation message, empty when the error is not about a field
 * @param requestId   matches the X-Request-Id header and the server log lines for this request
 */
public record HttpErrorInfo(
        ZonedDateTime timestamp,
        int status,
        String code,
        String path,
        String message,
        Map<String, String> fieldErrors,
        String requestId) {

    public static HttpErrorInfo of(int status, String code, String path, String message, String requestId) {
        return new HttpErrorInfo(ZonedDateTime.now(), status, code, path, message, Map.of(), requestId);
    }
}
