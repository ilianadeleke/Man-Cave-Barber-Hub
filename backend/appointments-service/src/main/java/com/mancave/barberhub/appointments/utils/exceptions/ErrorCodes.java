package com.mancave.barberhub.appointments.utils.exceptions;

/**
 * Error codes shared by every service. The frontend maps each code to an EN/FR message.
 * A feature-specific code (for example SLOT_TAKEN) can be passed to an exception directly;
 * add it to the frontend's error-messages.ts and to en.json / fr.json at the same time.
 */
public final class ErrorCodes {

    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String INVALID_INPUT = "INVALID_INPUT";
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String CONFLICT = "CONFLICT";
    public static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    public static final String UNEXPECTED = "UNEXPECTED";

    private ErrorCodes() {
    }
}
