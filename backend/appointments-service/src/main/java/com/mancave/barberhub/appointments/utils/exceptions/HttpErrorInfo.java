package com.mancave.barberhub.appointments.utils.exceptions;

import java.time.ZonedDateTime;
import java.util.Map;

public record HttpErrorInfo(
        ZonedDateTime timestamp,
        int status,
        String path,
        String message,
        Map<String, String> fieldErrors) {

    public static HttpErrorInfo of(int status, String path, String message) {
        return new HttpErrorInfo(ZonedDateTime.now(), status, path, message, Map.of());
    }
}
