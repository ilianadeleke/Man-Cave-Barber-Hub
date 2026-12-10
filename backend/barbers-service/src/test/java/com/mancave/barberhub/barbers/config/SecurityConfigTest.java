
package com.mancave.barberhub.barbers.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private final SecurityConfig securityConfig =
            new SecurityConfig();

    @Test
    void shouldConvertAdminRole() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("auth0|test-admin")
                .claim(
                        SecurityConfig.ROLES_CLAIM,
                        List.of("ADMIN")
                )
                .build();

        var authentication = securityConfig
                .jwtAuthenticationConverter()
                .convert(jwt);

        assertNotNull(authentication);

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN")
                        )
        );
    }

    @Test
    void shouldConvertMultipleRoles() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("auth0|test-user")
                .claim(
                        SecurityConfig.ROLES_CLAIM,
                        List.of("BARBER", "CUSTOMER")
                )
                .build();

        var authentication = securityConfig
                .jwtAuthenticationConverter()
                .convert(jwt);

        assertNotNull(authentication);

        assertEquals(
                2,
                authentication.getAuthorities().size()
        );
    }

    @Test
    void shouldNotGrantRolesWhenClaimIsMissing() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("auth0|test-user")
                .build();

        var authentication = securityConfig
                .jwtAuthenticationConverter()
                .convert(jwt);

        assertNotNull(authentication);

        assertTrue(
                authentication.getAuthorities().isEmpty()
        );
    }
}
