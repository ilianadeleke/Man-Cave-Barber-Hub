package com.mancave.barberhub.customers.utils.security;

import java.util.Set;


public record AuthenticatedUser(String auth0UserId, String email, boolean emailVerified, Set<String> roles) {

    public AuthenticatedUser {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
