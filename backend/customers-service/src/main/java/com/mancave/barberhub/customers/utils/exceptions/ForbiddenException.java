package com.mancave.barberhub.customers.utils.exceptions;

/** 403 Forbidden: the user is logged in but their role does not allow this action. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
