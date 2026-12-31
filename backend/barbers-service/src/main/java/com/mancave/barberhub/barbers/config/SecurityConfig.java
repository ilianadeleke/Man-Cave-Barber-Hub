
package com.mancave.barberhub.barbers.config;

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
public class SecurityConfig {

    public static final String ROLES_CLAIM =
            "https://mancave-barberhub/roles";

    public static final String EMAIL_CLAIM =
            "https://mancave-barberhub/email";

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/actuator/health")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/internal/barbers/*/contact")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/barbers"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/barbers"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/v1/barbers/*", "/api/v1/barbers/*/photo")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/v1/barbers/*/deactivation-preview")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/v1/barbers/*", "/api/v1/barbers/*/photo")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/v1/barbers/active")
                        .permitAll()

                        .requestMatchers(
                                "/api/v1/barbers/me/availability",
                                "/api/v1/barbers/me/availability/**",
                                "/api/v1/barbers/me/time-off",
                                "/api/v1/barbers/me/time-off/**"
                        )
                        .hasRole("BARBER")

                        .requestMatchers(HttpMethod.GET, "/api/v1/barbers/*/availability")
                        .hasAnyRole("CUSTOMER", "BARBER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/v1/barbers/*/availability")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                "/api/v1/barbers/*/time-off",
                                "/api/v1/barbers/*/time-off/*"
                        )
                        .hasRole("ADMIN")

                        .anyRequest()
                        .denyAll()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName(
                ROLES_CLAIM
        );

        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return converter;
    }
}
