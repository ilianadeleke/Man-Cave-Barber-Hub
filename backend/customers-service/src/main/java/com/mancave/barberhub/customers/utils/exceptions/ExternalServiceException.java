package com.mancave.barberhub.customers.utils.exceptions;

/** 503 Service Unavailable: an external service (Auth0) could not be reached or refused the call. */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
