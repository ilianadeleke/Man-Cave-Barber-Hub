package com.mancave.barberhub.customers.utils.security;

import java.util.Set;

/**
 * The logged-in user, built from the headers the gateway adds (see {@link UserHeaders}).
 * Add a parameter of this type to a controller method to receive it.
 *
 * @param auth0UserId   the token's "sub" claim, e.g. "auth0|abc..." or "google-oauth2|123..."
 * @param email         the login email (may be null if the token has none)
 * @param emailVerified whether Auth0 has verified the email
 * @param roles         role names, e.g. CUSTOMER
 */
public record AuthenticatedUser(String auth0UserId, String email, boolean emailVerified, Set<String> roles) {

    public AuthenticatedUser {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
