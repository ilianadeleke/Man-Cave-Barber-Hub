package com.mancave.barberhub.appointments.utils.exceptions;

public class NotFoundException extends RuntimeException {

    private final String code;

    public NotFoundException(String message) {
        this(ErrorCodes.NOT_FOUND, message);
    }

    public NotFoundException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
