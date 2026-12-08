package com.mancave.barberhub.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.ReactiveAuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authorization.AuthorizationContext;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    // Role names as they appear in the Auth0 roles claim (the converter below adds "ROLE_").
    static final String CUSTOMER = "CUSTOMER";

    @Value("${app.security.enabled}")
    private boolean securityEnabled;

    @Value("${app.security.roles-claim}")
    private String rolesClaim;

    @Value("${app.security.email-verified-claim}")
    private String emailVerifiedClaim;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(Customizer.withDefaults());

        if (!securityEnabled) {
            http.authorizeExchange(auth -> auth.anyExchange().permitAll());
            return http.build();
        }

        http
            .authorizeExchange(auth -> auth
                .pathMatchers("/actuator/health").permitAll()

                // MCBH-15: anyone can create a customer account (email + password form).
                .pathMatchers(HttpMethod.POST, "/api/v1/customers/signup").permitAll()

                // MCBH-15: the logged-in customer's own profile (profile completion after Google,
                // profile, resend verification email). New accounts get CUSTOMER from the Auth0 Action.
                .pathMatchers("/api/v1/customers/me", "/api/v1/customers/me/**").hasRole(CUSTOMER)

                // MCBH-15: a customer must verify their email before their first booking.
                // Holding a slot and confirming a booking (UC-01) need a verified email.
                .pathMatchers(HttpMethod.POST, "/api/v1/appointments/holds", "/api/v1/appointments")
                    .access(customerWithVerifiedEmail())

                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    /** Allows the request only for a CUSTOMER whose token says the email is verified. */
    private ReactiveAuthorizationManager<AuthorizationContext> customerWithVerifiedEmail() {
        return (authentication, context) -> authentication
            .filter(Authentication::isAuthenticated)
            .filter(JwtAuthenticationToken.class::isInstance)
            .cast(JwtAuthenticationToken.class)
            .map(token -> hasRole(token, CUSTOMER)
                && Boolean.TRUE.equals(token.getToken().getClaimAsBoolean(emailVerifiedClaim)))
            .map(AuthorizationDecision::new)
            .defaultIfEmpty(new AuthorizationDecision(false));
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
            .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }

    private ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(rolesClaim);
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}
