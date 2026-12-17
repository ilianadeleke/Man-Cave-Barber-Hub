package com.mancave.barberhub.barbers.domainclientlayer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import com.mancave.barberhub.barbers.utils.exceptions.ConflictException;
import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.i18n.LocaleContextHolder;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeDependenciesClientTest {
    private static final UUID SERVICE_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID BARBER_ID = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID ACCOUNT_ID = UUID.fromString("00000000-0000-4000-8000-000000000003");
    private static final String TEST_KEY = "test-only-key";
    private HttpServer server;
    private String baseUrl;
    private EmployeeDependenciesClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setup() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new EmployeeDependenciesClient(baseUrl, baseUrl, TEST_KEY);
        LocaleContextHolder.setLocale(Locale.ENGLISH);
    }

    @AfterEach
    void cleanup() {
        LocaleContextHolder.resetLocaleContext();
        if (server != null) server.stop(0);
    }

    private void reply(HttpExchange exchange, int status, String body) throws IOException {
        try {
            if (body == null) {
                exchange.sendResponseHeaders(status, -1);
            } else {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        } finally {
            exchange.close();
        }
    }

    private void catalog(int status, String body) {
        server.createContext("/api/v1/services", exchange -> reply(exchange, status, body));
    }

    private void accounts(int status, String body) {
        server.createContext("/internal/barber-accounts", exchange -> {
            exchange.getRequestBody().readAllBytes();
            reply(exchange, status, body);
        });
    }

    private BarberResponseDTO barber() {
        return new BarberResponseDTO(BARBER_ID, "Test", "Barber", "barber@example.test",
                "5145550100", new BigDecimal("60"), new BigDecimal("40"),
                BarberStatusEnum.ACTIVE, null, null, Set.of(SERVICE_ID), null);
    }

    @Test
    void resolvesBarberByAuth0IdWithInternalKey() throws Exception {
        var request = new AtomicReference<String>();
        var key = new AtomicReference<String>();
        var method = new AtomicReference<String>();
        server.createContext("/internal/barber-accounts/resolve", exchange -> {
            method.set(exchange.getRequestMethod());
            key.set(exchange.getRequestHeaders().getFirst("X-Shop02-Key"));
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reply(exchange, 200, "{\"barberId\":\"" + BARBER_ID + "\"}");
        });
        assertEquals(BARBER_ID, client.findLinkedBarberId("auth0|employee").orElseThrow());
        assertEquals(TEST_KEY, key.get());
        assertEquals("POST", method.get());
        assertEquals("auth0|employee", mapper.readTree(request.get()).path("auth0UserId").asText());
    }

    @Test
    void treatsMissingLinkAsEmpty() {
        accounts(404, null);
        assertTrue(client.findLinkedBarberId("auth0|employee").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 503})
    void failsClosedWhenAccountLookupFails(int status) {
        accounts(status, "{}");
        assertThrows(EmployeeIntegrationException.class, () -> client.findLinkedBarberId("auth0|employee"));
    }

    @Test
    void acceptsExistingActiveService() {
        catalog(200, "[{\"serviceId\":\"" + SERVICE_ID + "\",\"active\":true,\"name\":\"Haircut\"}]");
        assertDoesNotThrow(() -> client.validateServices(Set.of(SERVICE_ID)));
    }

    @Test
    void rejectsInactiveService() {
        catalog(200, "[{\"serviceId\":\"" + SERVICE_ID + "\",\"active\":false}]");
        assertEquals("error.employee.services", assertThrows(InvalidInputException.class,
                () -> client.validateServices(Set.of(SERVICE_ID))).getMessage());
    }

    @Test
    void rejectsUnknownService() {
        catalog(200, "[]");
        assertThrows(InvalidInputException.class, () -> client.validateServices(Set.of(SERVICE_ID)));
    }

    @Test
    void rejectsMissingInternalKey() {
        var unconfigured = new EmployeeDependenciesClient(baseUrl, baseUrl, "");
        assertEquals("error.employee.unavailable", assertThrows(EmployeeIntegrationException.class,
                () -> unconfigured.validateServices(Set.of(SERVICE_ID))).getMessage());
    }

    @Test
    void handlesEmptyCatalogResponse() {
        catalog(204, null);
        assertEquals("error.employee.unavailable", assertThrows(EmployeeIntegrationException.class,
                () -> client.validateServices(Set.of(SERVICE_ID))).getMessage());
    }

    @Test
    void handlesCatalogFailure() {
        catalog(503, "{}");
        assertEquals("error.employee.unavailable", assertThrows(EmployeeIntegrationException.class,
                () -> client.validateServices(Set.of(SERVICE_ID))).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "fr"})
    void provisionsAccountWithCorrectRequestAndLanguage(String language) throws Exception {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(language));
        var request = new AtomicReference<String>();
        var key = new AtomicReference<String>();
        var method = new AtomicReference<String>();
        server.createContext("/internal/barber-accounts", exchange -> {
            method.set(exchange.getRequestMethod());
            key.set(exchange.getRequestHeaders().getFirst("X-Shop02-Key"));
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reply(exchange, 200, "{\"accountId\":\"" + ACCOUNT_ID + "\",\"invitationRequested\":true}");
        });
        var result = client.provision(barber());
        assertEquals(ACCOUNT_ID, result.accountId());
        assertTrue(result.invitationRequested());
        assertEquals("POST", method.get());
        assertEquals(TEST_KEY, key.get());
        JsonNode json = mapper.readTree(request.get());
        assertEquals(BARBER_ID.toString(), json.path("barberId").asText());
        assertEquals("barber@example.test", json.path("email").asText());
        assertEquals("Test", json.path("firstName").asText());
        assertEquals("Barber", json.path("lastName").asText());
        assertEquals(language.toUpperCase(Locale.ROOT), json.path("language").asText());
    }

    @Test
    void preservesInvitationFailureFlag() {
        accounts(200, "{\"accountId\":\"" + ACCOUNT_ID + "\",\"invitationRequested\":false}");
        assertFalse(client.provision(barber()).invitationRequested());
    }

    @Test
    void handlesDuplicateEmail() {
        accounts(409, "{}");
        ConflictException ex = assertThrows(ConflictException.class, () -> client.provision(barber()));
        assertEquals("error.employee.emailTaken", ex.getMessage());
        assertEquals("email", ex.getField());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 422})
    void handlesInvalidAccountRequest(int status) {
        accounts(status, "{}");
        assertEquals("error.validation.invalidFields", assertThrows(InvalidInputException.class,
                () -> client.provision(barber())).getMessage());
    }

    @Test
    void handlesUncertainAccountFailure() {
        accounts(503, "{}");
        assertEquals("error.employee.pending", assertThrows(EmployeeIntegrationException.class,
                () -> client.provision(barber())).getMessage());
    }

    @Test
    void handlesMissingAccountResponse() {
        accounts(204, null);
        assertEquals("error.employee.pending", assertThrows(EmployeeIntegrationException.class,
                () -> client.provision(barber())).getMessage());
    }

    @Test
    void handlesMissingAccountId() {
        accounts(200, "{\"invitationRequested\":true}");
        assertEquals("error.employee.pending", assertThrows(EmployeeIntegrationException.class,
                () -> client.provision(barber())).getMessage());
    }

    @Test
    void handlesMalformedAccountResponse() {
        accounts(200, "not valid json");
        assertEquals("error.employee.pending", assertThrows(EmployeeIntegrationException.class,
                () -> client.provision(barber())).getMessage());
    }
}
