package com.mancave.barberhub.customers.domainclientlayer;

import org.springframework.boot.context.properties.ConfigurationProperties;


@ConfigurationProperties(prefix = "app.auth0")
public record Auth0Properties(String domain, String managementClientId, String managementClientSecret,
                              String databaseConnection) {

    public static final String DEFAULT_DATABASE_CONNECTION = "Username-Password-Authentication";

    public Auth0Properties {
        if (databaseConnection == null || databaseConnection.isBlank()) {
            databaseConnection = DEFAULT_DATABASE_CONNECTION;
        }
    }

    public boolean isConfigured() {
        return notBlank(domain) && notBlank(managementClientId) && notBlank(managementClientSecret);
    }

    /** "https://your-tenant.ca.auth0.com", whether or not the domain was entered with https:// or a trailing slash. */
    public String baseUrl() {
        String host = domain.trim()
                .replaceFirst("^https?://", "")
                .replaceAll("/+$", "");
        return "https://" + host;
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
