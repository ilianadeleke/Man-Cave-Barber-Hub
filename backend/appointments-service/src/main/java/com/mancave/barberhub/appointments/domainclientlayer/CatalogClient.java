package com.mancave.barberhub.appointments.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mancave.barberhub.appointments.utils.exceptions.DependencyUnavailableException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class CatalogClient {

    static final String UNAVAILABLE = "error.slots.unavailable";
    static final String SERVICE_NOT_FOUND = "error.slots.serviceNotFound";

    private final RestClient client;
    private final String catalogUrl;

    public CatalogClient(@Value("${CATALOG_SERVICE_URL:http://localhost:7003}") String catalogUrl) {
        this.catalogUrl = catalogUrl;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    // Public endpoint: only active services are found.
    public CatalogService getService(UUID serviceId) {
        try {
            CatalogService service = client.get()
                    .uri(catalogUrl + "/api/v1/services/{serviceId}", serviceId)
                    .headers(RequestIds::forward)
                    .retrieve()
                    .body(CatalogService.class);
            if (service == null || service.durationMinutes() <= 0 || service.price() == null) {
                throw new DependencyUnavailableException(UNAVAILABLE);
            }
            return service;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new NotFoundException(SERVICE_NOT_FOUND);
        } catch (RestClientException ex) {
            throw new DependencyUnavailableException(UNAVAILABLE);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CatalogService(UUID serviceId, String name, int durationMinutes, BigDecimal price) { }
}
