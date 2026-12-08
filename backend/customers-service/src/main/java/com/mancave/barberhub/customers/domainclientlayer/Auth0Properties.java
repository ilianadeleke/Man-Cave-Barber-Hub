package com.mancave.barberhub.customers.domainclientlayer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for calling the Auth0 Management API (create users at signup, resend the
 * verification email). They come from an M2M application authorized for the Management API
 * with the create:users, delete:users and update:users scopes.
 *
 * @param domain                 the tenant domain, e.g. "man-cave-barber-hub.ca.auth0.com" (not a custom domain)
 * @param managementClientId     the M2M application's client ID
 * @param managementClientSecret the M2M application's client secret (never commit it)
 * @param databaseConnection     the Auth0 database connection for email + password accounts
 */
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
