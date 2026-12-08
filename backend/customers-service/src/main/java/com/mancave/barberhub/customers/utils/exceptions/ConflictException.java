package com.mancave.barberhub.customers.utils.exceptions;

import lombok.Getter;

/**
 * 409 Conflict: the request is valid but clashes with existing data (for example an email
 * or phone number that another account already uses).
 *
 * <p>When {@code field} is set, the handler also returns it in {@code fieldErrors}
 * (for example {@code {"email": "..."}}), so the frontend knows which message to show.</p>
 */
@Getter
public class ConflictException extends RuntimeException {

    private final String field;

    public ConflictException(String message) {
        this(message, null);
    }

    public ConflictException(String message, String field) {
        super(message);
        this.field = field;
    }
}
