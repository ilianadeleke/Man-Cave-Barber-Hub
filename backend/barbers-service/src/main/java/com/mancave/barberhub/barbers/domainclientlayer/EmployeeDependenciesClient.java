package com.mancave.barberhub.barbers.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;
import com.mancave.barberhub.barbers.utils.exceptions.ConflictException;
import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class EmployeeDependenciesClient {
    private final RestClient client;
    private final String accountsUrl;
    private final String catalogUrl;
    private final String key;

    public EmployeeDependenciesClient(@Value("${CUSTOMERS_SERVICE_URL:http://localhost:7001}") String accountsUrl,
            @Value("${CATALOG_SERVICE_URL:http://localhost:7003}") String catalogUrl,
            @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.accountsUrl = accountsUrl;
        this.catalogUrl = catalogUrl;
        this.key = key;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(45000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public void validateServices(Set<UUID> ids) {
        if (key.isBlank()) throw new EmployeeIntegrationException("error.employee.unavailable");
        try {
            CatalogItem[] items = client.get().uri(catalogUrl + "/api/v1/services")
                    .retrieve().body(CatalogItem[].class);
            if (items == null) throw new EmployeeIntegrationException("error.employee.unavailable");
            Set<UUID> active = Arrays.stream(items).filter(CatalogItem::active)
                    .map(CatalogItem::serviceId).collect(Collectors.toSet());
            if (!active.containsAll(ids)) throw new InvalidInputException("error.employee.services");
        } catch (RestClientException ex) {
            throw new EmployeeIntegrationException("error.employee.unavailable");
        }
    }

    public Result provision(BarberResponseDTO barber) {
        String language = "fr".equals(LocaleContextHolder.getLocale().getLanguage()) ? "FR" : "EN";
        try {
            Result result = client.post().uri(accountsUrl + "/internal/barber-accounts")
                    .header("X-Shop02-Key", key)
                    .body(new Request(barber.barberId(), barber.email(), barber.firstName(), barber.lastName(), language))
                    .retrieve().body(Result.class);
            if (result == null || result.accountId() == null) {
                throw new EmployeeIntegrationException("error.employee.pending");
            }
            return result;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 409) throw new ConflictException("error.employee.emailTaken", "email");
            if (ex.getStatusCode().value() == 422 || ex.getStatusCode().value() == 400) {
                throw new InvalidInputException("error.validation.invalidFields");
            }
            throw new EmployeeIntegrationException("error.employee.pending");
        } catch (RestClientException ex) {
            throw new EmployeeIntegrationException("error.employee.pending");
        }
    }

    public Optional<UUID> findLinkedBarberId(String auth0UserId) {
        if (key.isBlank()) throw new EmployeeIntegrationException("error.employee.unavailable");
        try {
            ProfileLink result = client.post().uri(accountsUrl + "/internal/barber-accounts/resolve")
                    .header("X-Shop02-Key", key)
                    .body(new ProfileLookup(auth0UserId))
                    .retrieve().body(ProfileLink.class);
            if (result == null || result.barberId() == null) {
                throw new EmployeeIntegrationException("error.employee.unavailable");
            }
            return Optional.of(result.barberId());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) return Optional.empty();
            throw new EmployeeIntegrationException("error.employee.unavailable");
        } catch (RestClientException ex) {
            throw new EmployeeIntegrationException("error.employee.unavailable");
        }
    }

    public record ProfileLookup(String auth0UserId) { }
    public record ProfileLink(UUID barberId) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CatalogItem(UUID serviceId, boolean active) { }
    public record Request(UUID barberId, String email, String firstName, String lastName, String language) { }
    public record Result(UUID accountId, boolean invitationRequested) { }
}
