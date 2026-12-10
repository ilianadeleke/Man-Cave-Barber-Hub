package com.mancave.barberhub.customers.domainclientlayer;

import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.utils.exceptions.ConflictException;
import com.mancave.barberhub.customers.utils.exceptions.ExternalServiceException;
import com.mancave.barberhub.customers.utils.exceptions.FieldValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class Auth0ManagementClientTest {

    private static final String BASE = "https://mcbh-test.ca.auth0.com";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), ZoneOffset.UTC);
    private static final Auth0Properties PROPERTIES =
            new Auth0Properties("https://mcbh-test.ca.auth0.com/", "m2m-client-id", "m2m-secret", null);
    private static final Auth0NewUser ALEX =
            new Auth0NewUser("alex@mail.com", "S3cure-pass!", "Alex", "Martin", LanguageEnum.FR);

    private MockRestServiceServer server;
    private Auth0ManagementClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new Auth0ManagementClient(builder.build(), PROPERTIES, CLOCK);
    }

    private void expectToken() {
        server.expect(once(), requestTo(BASE + "/oauth/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.grant_type").value("client_credentials"))
                .andExpect(jsonPath("$.audience").value(BASE + "/api/v2/"))
                .andRespond(withSuccess("{\"access_token\":\"mgmt-token\",\"expires_in\":86400}",
                        MediaType.APPLICATION_JSON));
    }


    @Test
    void requestsToAuth0_haveConnectAndReadTimeouts() {
        SimpleClientHttpRequestFactory factory = Auth0ManagementClient.requestFactoryWithTimeouts();

        assertThat(ReflectionTestUtils.getField(factory, "connectTimeout"))
                .isEqualTo((int) Auth0ManagementClient.CONNECT_TIMEOUT.toMillis());
        assertThat(ReflectionTestUtils.getField(factory, "readTimeout"))
                .isEqualTo((int) Auth0ManagementClient.READ_TIMEOUT.toMillis());
    }

    @Test
    void createUser_sendsTheUserToTheDatabaseConnection_andReturnsItsId() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer mgmt-token"))
                .andExpect(jsonPath("$.connection").value(Auth0Properties.DEFAULT_DATABASE_CONNECTION))
                .andExpect(jsonPath("$.email").value("alex@mail.com"))
                .andExpect(jsonPath("$.password").value("S3cure-pass!"))
                .andExpect(jsonPath("$.given_name").value("Alex"))
                .andExpect(jsonPath("$.family_name").value("Martin"))
                .andExpect(jsonPath("$.verify_email").value(true))
                .andExpect(jsonPath("$.user_metadata.preferred_language").value("fr"))
                .andRespond(withSuccess("{\"user_id\":\"auth0|new-user\",\"email\":\"alex@mail.com\"}",
                        MediaType.APPLICATION_JSON));

        String auth0UserId = client.createUser(ALEX);

        assertThat(auth0UserId).isEqualTo("auth0|new-user");
        server.verify();
    }

    @Test
    void createBarberUser_skipsInitialVerificationEmail() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.verify_email").value(false))
                .andRespond(withSuccess("{\"user_id\":\"auth0|barber\"}", MediaType.APPLICATION_JSON));
        assertThat(client.createUser(ALEX, false)).isEqualTo("auth0|barber");
        server.verify();
    }

    @Test
    void assignRole_sendsConfiguredRoleId() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users/auth0%7Cbarber/roles"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer mgmt-token"))
                .andExpect(jsonPath("$.roles[0]").value("rol_test_barber"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        client.assignRole("auth0|barber", "rol_test_barber");
        server.verify();
    }

    @Test
    void assignRole_whenAuth0Refuses_throws() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users/auth0%7Cbarber/roles"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> client.assignRole("auth0|barber", "rol_test_barber"))
                .isInstanceOf(ExternalServiceException.class);
        server.verify();
    }

    @Test
    void sendPasswordSetupEmail_requestsEmailFromAuthenticationApi() {
        server.expect(requestTo(BASE + "/dbconnections/change_password"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.client_id").value("spa-test"))
                .andExpect(jsonPath("$.email").value("alex@mail.com"))
                .andExpect(jsonPath("$.connection").value(Auth0Properties.DEFAULT_DATABASE_CONNECTION))
                .andRespond(withSuccess("Email requested", MediaType.TEXT_PLAIN));
        client.sendPasswordSetupEmail("alex@mail.com", "spa-test");
        server.verify();
    }

    @Test
    void createUser_whenAuth0AlreadyHasTheEmail_throwsConflictOnEmail() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statusCode\":409,\"error\":\"Conflict\",\"message\":\"The user already exists.\"}"));

        assertThatThrownBy(() -> client.createUser(ALEX))
                .isInstanceOf(ConflictException.class)
                .extracting("field").isEqualTo("email");
    }

    @Test
    void createUser_whenThePasswordIsTooWeak_throwsFieldValidationOnPassword() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statusCode\":400,\"message\":\"PasswordStrengthError: Password is too weak\"}"));

        assertThatThrownBy(() -> client.createUser(ALEX))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field").isEqualTo("password");
    }

    @Test
    void createUser_whenAuth0IsDown_throwsExternalServiceException() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users")).andRespond(withServerError());

        assertThatThrownBy(() -> client.createUser(ALEX))
                .isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void createUser_whenNotConfigured_throwsExternalServiceException() {
        Auth0ManagementClient notConfigured = new Auth0ManagementClient(
                RestClient.builder(), new Auth0Properties(null, null, null, null), CLOCK);

        assertThatThrownBy(() -> notConfigured.createUser(ALEX))
                .isInstanceOf(ExternalServiceException.class);
    }


    @Test
    void deleteUser_deletesTheUserInAuth0() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users/auth0%7Cnew-user"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("Authorization", "Bearer mgmt-token"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        client.deleteUser("auth0|new-user");

        server.verify();
    }

    @Test
    void deleteUser_whenAuth0Fails_doesNotThrow() {
        expectToken();
        server.expect(requestTo(BASE + "/api/v2/users/auth0%7Cnew-user")).andRespond(withServerError());

        assertThatCode(() -> client.deleteUser("auth0|new-user")).doesNotThrowAnyException();
    }


    @Test
    void sendVerificationEmail_getsATokenOnceAndReusesIt() {
        expectToken();
        server.expect(times(2), requestTo(BASE + "/api/v2/jobs/verification-email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer mgmt-token"))
                .andExpect(jsonPath("$.user_id").value("auth0|abc"))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.sendVerificationEmail("auth0|abc");
        client.sendVerificationEmail("auth0|abc");

        server.verify();
    }

    @Test
    void sendVerificationEmail_whenTheTokenRequestFails_throwsExternalServiceException() {
        server.expect(requestTo(BASE + "/oauth/token")).andRespond(withServerError());

        assertThatThrownBy(() -> client.sendVerificationEmail("auth0|abc"))
                .isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void sendVerificationEmail_whenNotConfigured_throwsExternalServiceException() {
        Auth0ManagementClient notConfigured = new Auth0ManagementClient(
                RestClient.builder(), new Auth0Properties(null, null, null, null), CLOCK);

        assertThatThrownBy(() -> notConfigured.sendVerificationEmail("auth0|abc"))
                .isInstanceOf(ExternalServiceException.class);
    }
}
