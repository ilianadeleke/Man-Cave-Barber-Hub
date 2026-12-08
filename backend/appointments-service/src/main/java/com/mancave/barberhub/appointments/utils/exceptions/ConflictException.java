package com.mancave.barberhub.appointments.utils.exceptions;

/**
 * The request is valid but clashes with the current state, for example a time slot that was just
 * booked by someone else. Returns 409. Pass a specific code such as "SLOT_TAKEN" when the user
 * needs a specific message.
 */
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String message) {
        this(ErrorCodes.CONFLICT, message);
    }

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
