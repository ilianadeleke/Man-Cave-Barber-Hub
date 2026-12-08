package com.mancave.barberhub.customers.utils.exceptions;

/** 401 Unauthorized: the request does not come from a logged-in user. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
