package com.mancave.barberhub.customers.utils.exceptions;

import lombok.Getter;

/**
 * 422 Unprocessable Entity for one field that failed a check the annotations can't do
 * (for example Auth0 refusing a weak password). Returned in {@code fieldErrors}.
 *
 * @see GlobalControllerExceptionHandler
 */
@Getter
public class FieldValidationException extends RuntimeException {

    private final String field;

    /**
     * @param field      the request field, e.g. "password"
     * @param messageKey a key from messages.properties
     */
    public FieldValidationException(String field, String messageKey) {
        super(messageKey);
        this.field = field;
    }
}
