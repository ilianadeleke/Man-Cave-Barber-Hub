package com.mancave.barberhub.appointments.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class ShopHoursSecurityConfig {
    public static final String ROLES_CLAIM = "https://mancave-barberhub/roles";

    @Bean
    SecurityFilterChain shopHoursFilterChain(HttpSecurity http) throws Exception {
        return http.securityMatcher("/api/v1/shop-hours", "/api/v1/shop-hours/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/shop-hours").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/shop-hours").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/shop-hours/closed-dates").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/shop-hours/closed-dates/*").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(shopHoursJwtConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter shopHoursJwtConverter() {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(ROLES_CLAIM);
        authorities.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
