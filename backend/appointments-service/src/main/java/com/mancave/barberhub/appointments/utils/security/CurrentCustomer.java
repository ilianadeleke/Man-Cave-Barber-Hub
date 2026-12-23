package com.mancave.barberhub.appointments.utils.security;

import com.mancave.barberhub.appointments.utils.exceptions.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Who is booking. With security on, the subject of the token this service validated itself.
// With SECURITY_ENABLED=false (local only), the X-User-Sub header, like customers-service.
public final class CurrentCustomer {

    public static final String USER_SUB_HEADER = "X-User-Sub";

    private CurrentCustomer() {
    }

    public static String sub(Authentication authentication, String userSubHeader) {
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return jwt.getToken().getSubject();
        }
        if (userSubHeader != null && !userSubHeader.isBlank()) {
            return userSubHeader.trim();
        }
        throw new UnauthorizedException("error.unauthorized");
    }
}
