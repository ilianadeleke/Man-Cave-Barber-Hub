package com.mancave.barberhub.apigateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Passes the logged-in user's identity to the microservices as headers, taken from the Auth0
 * token the gateway has already validated. The services don't validate tokens themselves
 * (only the gateway is public), so they read these headers instead.
 *
 * <p>Any X-User-* header sent by the browser is removed first, so nobody can pretend to be
 * another user. The one exception: when security is turned off for local development, the
 * headers are passed through as sent, so you can test the services with curl or Postman.</p>
 *
 * <p>Keep the header names in sync with UserHeaders in each service.</p>
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(UserHeadersFilter.class);

    public static final String USER_SUB = "X-User-Sub";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_EMAIL_VERIFIED = "X-User-Email-Verified";
    public static final String USER_ROLES = "X-User-Roles";

    private static final List<String> USER_HEADERS = List.of(USER_SUB, USER_EMAIL, USER_EMAIL_VERIFIED, USER_ROLES);

    private final boolean securityEnabled;
    private final String rolesClaim;
    private final String emailClaim;
    private final String emailVerifiedClaim;

    public UserHeadersFilter(@Value("${app.security.enabled}") boolean securityEnabled,
                             @Value("${app.security.roles-claim}") String rolesClaim,
                             @Value("${app.security.email-claim}") String emailClaim,
                             @Value("${app.security.email-verified-claim}") String emailVerifiedClaim) {
        this.securityEnabled = securityEnabled;
        this.rolesClaim = rolesClaim;
        this.emailClaim = emailClaim;
        this.emailVerifiedClaim = emailVerifiedClaim;
        if (!securityEnabled) {
            log.warn("Security is OFF: X-User-* headers from clients are forwarded as-is. Never deploy like this.");
        }
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!securityEnabled) {
            return chain.filter(exchange);
        }
        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(authentication -> withUserHeaders(exchange, authentication.getToken()))
                .switchIfEmpty(Mono.fromSupplier(() -> withUserHeaders(exchange, null)))
                .flatMap(chain::filter);
    }

    private ServerWebExchange withUserHeaders(ServerWebExchange exchange, Jwt jwt) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    USER_HEADERS.forEach(headers::remove);
                    if (jwt == null) {
                        return; // public endpoint, no user
                    }
                    headers.set(USER_SUB, jwt.getSubject());

                    String email = jwt.getClaimAsString(emailClaim);
                    if (email != null) {
                        headers.set(USER_EMAIL, email);
                    }

                    boolean emailVerified = Boolean.TRUE.equals(jwt.getClaimAsBoolean(emailVerifiedClaim));
                    headers.set(USER_EMAIL_VERIFIED, String.valueOf(emailVerified));

                    List<String> roles = jwt.getClaimAsStringList(rolesClaim);
                    headers.set(USER_ROLES, roles == null ? "" : String.join(",", roles));
                })
                .build();
        return exchange.mutate().request(request).build();
    }

    // Runs before the routing filters that send the request to the service.
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
