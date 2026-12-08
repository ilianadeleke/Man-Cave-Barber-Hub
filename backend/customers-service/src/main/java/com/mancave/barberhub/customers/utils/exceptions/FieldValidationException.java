package com.mancave.barberhub.customers.utils.exceptions;

import lombok.Getter;


@Getter
public class FieldValidationException extends RuntimeException {

    private final String field;

    public FieldValidationException(String field, String messageKey) {
        super(messageKey);
        this.field = field;
    }
}
