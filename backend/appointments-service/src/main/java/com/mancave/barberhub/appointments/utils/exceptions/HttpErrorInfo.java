package com.mancave.barberhub.appointments.utils.exceptions;

import java.time.ZonedDateTime;
import java.util.Map;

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
