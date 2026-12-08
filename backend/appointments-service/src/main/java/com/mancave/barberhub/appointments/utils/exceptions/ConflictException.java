package com.mancave.barberhub.appointments.utils.exceptions;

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
