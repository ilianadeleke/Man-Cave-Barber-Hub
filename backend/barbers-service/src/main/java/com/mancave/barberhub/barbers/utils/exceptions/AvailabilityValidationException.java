package com.mancave.barberhub.barbers.utils.exceptions;

public class AvailabilityValidationException extends RuntimeException {

    private final transient Object[] arguments;

    public AvailabilityValidationException(String message, Object... arguments) {
        super(message);
        this.arguments = arguments.clone();
    }

    public Object[] getArguments() {
        return arguments.clone();
    }
}
