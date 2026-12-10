package com.mancave.barberhub.customers.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ExternalServiceException;
import com.mancave.barberhub.customers.utils.exceptions.FieldValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;


@Slf4j
@Component
public class Auth0ManagementClient {

    static final String UNAVAILABLE = "error.auth0.unavailable";
    private static final long TOKEN_EXPIRY_MARGIN_SECONDS = 60;

    // A slow Auth0 must not keep customers-service threads waiting forever.
    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final Auth0Properties properties;
    private final Clock clock;

    private String cachedToken;
    private Instant cachedTokenExpiresAt = Instant.EPOCH;

    @Autowired
    public Auth0ManagementClient(RestClient.Builder restClientBuilder, Auth0Properties properties, Clock clock) {
        this(restClientBuilder.requestFactory(requestFactoryWithTimeouts()).build(), properties, clock);
    }

    // Used by the tests, which give a RestClient bound to a mock server.
    Auth0ManagementClient(RestClient restClient, Auth0Properties properties, Clock clock) {
        this.restClient = restClient;
        this.properties = properties;
        this.clock = clock;
    }

    static SimpleClientHttpRequestFactory requestFactoryWithTimeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }

    
    // Creates an email + password user in the Auth0 database connection. Auth0 stores the
    // password and sends the "verify your email" message.
    public String createUser(Auth0NewUser user) {
        return createUser(user, true);
    }

    public String createUser(Auth0NewUser user, boolean sendVerificationEmail) {
        requireConfigured();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("connection", properties.databaseConnection());
        body.put("email", user.email());
        body.put("password", user.password());
        body.put("given_name", user.firstName());
        body.put("family_name", user.lastName());
        body.put("name", user.firstName() + " " + user.lastName());
        body.put("email_verified", false);
        body.put("verify_email", sendVerificationEmail);
        // Lets the verification email template pick English or French.
        body.put("user_metadata", Map.of("preferred_language", user.language().name().toLowerCase(Locale.ROOT)));

        try {
            CreatedUser created = restClient.post()
                    .uri(properties.baseUrl() + "/api/v2/users")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(CreatedUser.class);
            if (created == null || created.userId() == null) {
                throw new ExternalServiceException(UNAVAILABLE);
            }
            log.info("Created Auth0 user {}", created.userId());
            return created.userId();
        } catch (HttpClientErrorException ex) {
            throw translateCreateUserError(ex);
        } catch (RestClientException ex) {
            throw new ExternalServiceException(UNAVAILABLE, ex);
        }
    }

    
    // Deletes an Auth0 user. Used to undo {@link #createUser} when saving the customer fails,
    // so the person can sign up again with the same email. Never throws: a failure is logged.
    public void deleteUser(String auth0UserId) {
        try {
            restClient.delete()
                    .uri(properties.baseUrl() + "/api/v2/users/{id}", auth0UserId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .retrieve()
                    .toBodilessEntity();
            log.info("Deleted Auth0 user {} after a failed signup", auth0UserId);
        } catch (RuntimeException ex) {
            log.error("Could not delete Auth0 user {} after a failed signup. Delete it in the Auth0 dashboard.",
                    auth0UserId, ex);
        }
    }

    /** Asks Auth0 to send the "verify your email" message again to this user. */
    public void sendVerificationEmail(String auth0UserId) {
        requireConfigured();
        try {
            restClient.post()
                    .uri(properties.baseUrl() + "/api/v2/jobs/verification-email")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("user_id", auth0UserId))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Verification email requested for {}", auth0UserId);
        } catch (RestClientException ex) {
            throw new ExternalServiceException("error.auth0.verificationEmailFailed", ex);
        }
    }

    public void assignRole(String auth0UserId, String roleId) {
        requireConfigured();
        if (roleId == null || roleId.isBlank()) {
            throw new ExternalServiceException(UNAVAILABLE);
        }
        try {
            restClient.post()
                    .uri(properties.baseUrl() + "/api/v2/users/{id}/roles", auth0UserId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("roles", java.util.List.of(roleId)))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            throw new ExternalServiceException(UNAVAILABLE, ex);
        }
    }

    /** Request a password-setup email for a database-connection account. */
    public void sendPasswordSetupEmail(String email, String spaClientId) {
        requireConfigured();
        if (spaClientId == null || spaClientId.isBlank()) {
            throw new ExternalServiceException(UNAVAILABLE);
        }
        try {
            restClient.post()
                    .uri(properties.baseUrl() + "/dbconnections/change_password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("client_id", spaClientId, "email", email,
                            "connection", properties.databaseConnection()))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            throw new ExternalServiceException(UNAVAILABLE, ex);
        }
    }

    private RuntimeException translateCreateUserError(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        String details = ex.getResponseBodyAsString().toLowerCase(Locale.ROOT);

        if (status == 409) {
            return new ConflictException("error.customer.emailTaken", "email");
        }
        // e.g. {"statusCode":400,"message":"PasswordStrengthError: Password is too weak"}
        if (status == 400 && details.contains("password")) {
            return new FieldValidationException("password", "error.customer.passwordRejected");
        }
        if (status == 400 && details.contains("email")) {
            return new FieldValidationException("email", "validation.email.invalid");
        }
        log.error("Auth0 refused to create a user: {} {}", status, ex.getResponseBodyAsString());
        return new ExternalServiceException(UNAVAILABLE, ex);
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            log.error("Auth0 Management API is not configured (app.auth0.*)");
            throw new ExternalServiceException(UNAVAILABLE);
        }
    }

    private synchronized String accessToken() {
        if (cachedToken != null && clock.instant().isBefore(cachedTokenExpiresAt)) {
            return cachedToken;
        }

        TokenResponse response = restClient.post()
                .uri(properties.baseUrl() + "/oauth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "grant_type", "client_credentials",
                        "client_id", properties.managementClientId(),
                        "client_secret", properties.managementClientSecret(),
                        "audience", properties.baseUrl() + "/api/v2/"))
                .retrieve()
                .body(TokenResponse.class);

        if (response == null || response.accessToken() == null) {
            throw new ExternalServiceException(UNAVAILABLE);
        }

        cachedToken = response.accessToken();
        cachedTokenExpiresAt = clock.instant()
                .plusSeconds(Math.max(0, response.expiresIn() - TOKEN_EXPIRY_MARGIN_SECONDS));
        return cachedToken;
    }

    record TokenResponse(@JsonProperty("access_token") String accessToken,
                         @JsonProperty("expires_in") long expiresIn) {
    }

    record CreatedUser(@JsonProperty("user_id") String userId) {
    }
}
