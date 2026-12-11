package com.mancave.barberhub.appointments.utils.exceptions;

/** SHOP-05 requires HTTP 400 rather than the shared 422 validation response. */
public class ShopHoursValidationException extends RuntimeException {
    public ShopHoursValidationException(String messageKey) {
        super(messageKey);
    }
}
