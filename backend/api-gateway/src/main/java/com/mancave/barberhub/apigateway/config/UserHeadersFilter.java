package com.mancave.barberhub.apigateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;

import java.util.List;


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
        HttpHeaders headers = new HttpHeaders();
        exchange.getRequest().getHeaders().forEach((name, values) -> {
            if (USER_HEADERS.stream().noneMatch(name::equalsIgnoreCase)) {
                headers.addAll(name, values);
            }
        });

        if (jwt != null) {
            headers.set(USER_SUB, jwt.getSubject());

            String email = jwt.getClaimAsString(emailClaim);
            if (email != null) {
                headers.set(USER_EMAIL, email);
            }

            boolean emailVerified = Boolean.TRUE.equals(jwt.getClaimAsBoolean(emailVerifiedClaim));
            headers.set(USER_EMAIL_VERIFIED, String.valueOf(emailVerified));

            List<String> roles = jwt.getClaimAsStringList(rolesClaim);
            headers.set(USER_ROLES, roles == null ? "" : String.join(",", roles));
        }

        HttpHeaders forwarded = HttpHeaders.readOnlyHttpHeaders(headers);
        ServerHttpRequest request = new ServerHttpRequestDecorator(exchange.getRequest()) {
            @Override
            public HttpHeaders getHeaders() {
                return forwarded;
            }
        };
        return exchange.mutate().request(request).build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
