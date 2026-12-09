package com.mancave.barberhub.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class UserHeadersFilterTest {

    private static final String NS = "https://mancave-barberhub/";

    private final UserHeadersFilter filter =
            new UserHeadersFilter(true, NS + "roles", NS + "email", NS + "email_verified");

    @Test
    void loggedInUser_getsHeadersFromTheToken_andForgedHeadersAreReplaced() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("auth0|abc")
                .claim(NS + "roles", List.of("CUSTOMER"))
                .claim(NS + "email", "alex@mail.com")
                .claim(NS + "email_verified", true)
                .build();
        ServerWebExchange exchange = exchangeWith(
                MockServerHttpRequest.get("/api/v1/customers/me")
                        .header(UserHeadersFilter.USER_SUB, "auth0|someone-else")
                        .header(UserHeadersFilter.USER_ROLES, "ADMIN"),
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));

        HttpHeaders forwarded = runFilter(exchange);

        assertThat(forwarded.get(UserHeadersFilter.USER_SUB)).containsExactly("auth0|abc");
        assertThat(forwarded.get(UserHeadersFilter.USER_ROLES)).containsExactly("CUSTOMER");
        assertThat(forwarded.getFirst(UserHeadersFilter.USER_EMAIL)).isEqualTo("alex@mail.com");
        assertThat(forwarded.getFirst(UserHeadersFilter.USER_EMAIL_VERIFIED)).isEqualTo("true");
    }

    @Test
    void tokenWithoutEmailVerifiedClaim_isTreatedAsNotVerified() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("auth0|abc")
                .claim(NS + "roles", List.of("CUSTOMER"))
                .build();
        ServerWebExchange exchange = exchangeWith(MockServerHttpRequest.get("/api/v1/customers/me"),
                new JwtAuthenticationToken(jwt, List.of()));

        HttpHeaders forwarded = runFilter(exchange);

        assertThat(forwarded.getFirst(UserHeadersFilter.USER_EMAIL_VERIFIED)).isEqualTo("false");
        assertThat(forwarded.containsKey(UserHeadersFilter.USER_EMAIL)).isFalse();
    }

    @Test
    void anonymousRequest_hasAllUserHeadersRemoved() {
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/actuator/health")
                        .header(UserHeadersFilter.USER_SUB, "auth0|forged")
                        .header(UserHeadersFilter.USER_EMAIL_VERIFIED, "true"));

        HttpHeaders forwarded = runFilter(exchange);

        assertThat(forwarded.containsKey(UserHeadersFilter.USER_SUB)).isFalse();
        assertThat(forwarded.containsKey(UserHeadersFilter.USER_EMAIL_VERIFIED)).isFalse();
    }

    @Test
    void securityOff_forwardsClientHeadersAsIs_forLocalTesting() {
        UserHeadersFilter devFilter = new UserHeadersFilter(false, NS + "roles", NS + "email", NS + "email_verified");
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/customers/me")
                        .header(UserHeadersFilter.USER_SUB, "auth0|dev-user"));

        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        devFilter.filter(exchange, capture(captured)).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(UserHeadersFilter.USER_SUB))
                .isEqualTo("auth0|dev-user");
    }

    private static ServerWebExchange exchangeWith(MockServerHttpRequest.BaseBuilder<?> request, Principal principal) {
        return MockServerWebExchange.from(request).mutate().principal(Mono.just(principal)).build();
    }

    private HttpHeaders runFilter(ServerWebExchange exchange) {
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        filter.filter(exchange, capture(captured)).block();
        return captured.get().getRequest().getHeaders();
    }

    private static GatewayFilterChain capture(AtomicReference<ServerWebExchange> captured) {
        return exchange -> {
            captured.set(exchange);
            return Mono.empty();
        };
    }
}
