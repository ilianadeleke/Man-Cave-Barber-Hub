package com.mancave.barberhub.customers.utils.security;

/**
 * Headers the API gateway adds to every request after it has validated the Auth0 token.
 * The gateway removes any copy sent by the browser, so services can trust them.
 * Keep these names in sync with api-gateway's UserHeadersFilter.
 */
public final class UserHeaders {

    public static final String SUB = "X-User-Sub";
    public static final String EMAIL = "X-User-Email";
    public static final String EMAIL_VERIFIED = "X-User-Email-Verified";
    /** Comma-separated, e.g. "CUSTOMER" or "BARBER,ADMIN". */
    public static final String ROLES = "X-User-Roles";

    private UserHeaders() {
    }
}
