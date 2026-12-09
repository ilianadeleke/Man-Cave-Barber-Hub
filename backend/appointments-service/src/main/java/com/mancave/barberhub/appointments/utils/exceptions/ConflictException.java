package com.mancave.barberhub.appointments.utils.exceptions;

import lombok.Getter;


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
