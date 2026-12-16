package com.mancave.barberhub.appointments.utils.exceptions;

// Another service (barbers, catalog) could not answer: the client gets a 503.
public class DependencyUnavailableException extends RuntimeException {
    public DependencyUnavailableException(String message) {
        super(message);
    }
}
