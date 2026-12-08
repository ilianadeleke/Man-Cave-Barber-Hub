package com.mancave.barberhub.customers.utils.config;

import com.mancave.barberhub.customers.domainclientlayer.Auth0Properties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableConfigurationProperties(Auth0Properties.class)
public class ApplicationConfig {

    /** The shop's time zone, so "today" (e.g. a customer's registration date) is the shop's today. */
    public static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");

    // Injected instead of calling LocalDate.now() directly, so tests can use a fixed date.
    @Bean
    public Clock clock() {
        return Clock.system(SHOP_ZONE);
    }
}
