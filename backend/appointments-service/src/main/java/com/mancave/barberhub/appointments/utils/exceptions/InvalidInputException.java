package com.mancave.barberhub.appointments.utils.exceptions;

public class InvalidInputException extends RuntimeException {

    private final String code;

    public InvalidInputException(String message) {
        this(ErrorCodes.INVALID_INPUT, message);
    }

    public InvalidInputException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
