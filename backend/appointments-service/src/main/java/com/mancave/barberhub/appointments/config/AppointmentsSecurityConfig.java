package com.mancave.barberhub.appointments.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

// Booking endpoints. Shop hours keep their own chain in ShopHoursSecurityConfig.
@Configuration
public class AppointmentsSecurityConfig {

    @Bean
    SecurityFilterChain appointmentsFilterChain(HttpSecurity http,
                                                @Value("${app.security.enabled:true}") boolean securityEnabled,
                                                JwtAuthenticationConverter shopHoursJwtConverter) throws Exception {
        http.securityMatcher("/api/v1/appointments", "/api/v1/appointments/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!securityEnabled) {
            return http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
        }

        return http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/appointments/slots", "/api/v1/appointments/slots/week")
                        .hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/appointments/mine").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/appointments/{appointmentId}").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/appointments").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/appointments/{appointmentId}/cancel")
                        .hasRole("CUSTOMER")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(shopHoursJwtConverter)))
                .build();
    }
}
