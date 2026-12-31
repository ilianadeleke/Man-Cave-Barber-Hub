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
    static final String ADMIN = "ADMIN";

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
                .pathMatchers("/api/v1/backups/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/api/v1/shop-hours").permitAll()
                .pathMatchers("/api/v1/shop-hours", "/api/v1/shop-hours/**").hasRole(ADMIN)
                .pathMatchers("/api/v1/invoices/settings", "/api/v1/invoices/settings/**").hasRole(ADMIN)
                .pathMatchers(HttpMethod.GET, "/api/v1/invoices").hasRole(ADMIN)
                .pathMatchers(HttpMethod.POST, "/api/v1/invoices/{invoiceId}/resend").hasRole(ADMIN)
                .pathMatchers(HttpMethod.GET, "/api/v1/invoices/appointments/{appointmentId}").hasRole(CUSTOMER)
                .pathMatchers(HttpMethod.GET, "/api/v1/invoices/tax-rates", "/api/v1/invoices/shop-info").permitAll()

                .pathMatchers("/api/v1/barbers/me/availability", "/api/v1/barbers/me/availability/**",
                        "/api/v1/barbers/me/time-off", "/api/v1/barbers/me/time-off/**").hasRole("BARBER")
                .pathMatchers(HttpMethod.GET, "/api/v1/barbers/*/availability").hasAnyRole(CUSTOMER, "BARBER", ADMIN)
                .pathMatchers("/api/v1/barbers/*/availability", "/api/v1/barbers/*/time-off",
                        "/api/v1/barbers/*/time-off/*").hasRole(ADMIN)

                .pathMatchers(HttpMethod.POST, "/api/v1/barbers", "/api/v1/barbers/**").hasRole(ADMIN)
                .pathMatchers(HttpMethod.PUT, "/api/v1/barbers", "/api/v1/barbers/**").hasRole(ADMIN)
                .pathMatchers(HttpMethod.DELETE, "/api/v1/barbers", "/api/v1/barbers/**").hasRole(ADMIN)
                .pathMatchers(HttpMethod.GET, "/api/v1/barbers/active").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/v1/barbers", "/api/v1/barbers/**").hasRole(ADMIN)
                .pathMatchers(HttpMethod.POST, "/api/v1/customers/signup").permitAll()

                .pathMatchers(HttpMethod.POST, "/api/v1/client-errors").permitAll()

                .pathMatchers("/api/v1/customers/me", "/api/v1/customers/me/**").hasRole(CUSTOMER)
                .pathMatchers(HttpMethod.GET, "/api/v1/customers", "/api/v1/customers/{customerId:[0-9a-fA-F-]+}")
                .hasRole(ADMIN)
                    .pathMatchers(HttpMethod.GET, "/api/v1/appointments/slots", "/api/v1/appointments/slots/week",
                            "/api/v1/appointments/mine", "/api/v1/appointments/{appointmentId}").hasRole(CUSTOMER)
                    .pathMatchers(HttpMethod.POST, "/api/v1/appointments/{appointmentId}/cancel").hasRole(CUSTOMER)
                .pathMatchers(HttpMethod.POST, "/api/v1/appointments/holds", "/api/v1/appointments")
                    .access(customerWithVerifiedEmail())
                    .pathMatchers(HttpMethod.GET, "/api/v1/services/all").hasRole(ADMIN)
                    .pathMatchers(HttpMethod.GET, "/api/v1/services", "/api/v1/services/*").permitAll()
                    .pathMatchers("/api/v1/services", "/api/v1/services/**").hasRole(ADMIN)
                    .pathMatchers("/api/v1/rewards", "/api/v1/rewards/**").hasRole(ADMIN)

                .anyExchange().denyAll())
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
