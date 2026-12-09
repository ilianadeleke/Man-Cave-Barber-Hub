package com.mancave.barberhub.customers.utils.security;


public final class UserHeaders {

    public static final String SUB = "X-User-Sub";
    public static final String EMAIL = "X-User-Email";
    public static final String EMAIL_VERIFIED = "X-User-Email-Verified";

    /** Comma-separated, e.g. "CUSTOMER" or "BARBER,ADMIN". */
    public static final String ROLES = "X-User-Roles";

    private UserHeaders() {
    }
}
