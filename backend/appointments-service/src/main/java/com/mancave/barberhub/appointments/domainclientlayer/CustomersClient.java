package com.mancave.barberhub.appointments.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Component
public class CustomersClient {

    private final RestClient client;
    private final String customersUrl;

    public CustomersClient(@Value("${CUSTOMERS_SERVICE_URL:http://localhost:7001}") String customersUrl) {
        this.customersUrl = customersUrl;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public Optional<Profile> findProfile(String customerSub) {
        try {
            return Optional.ofNullable(client.get()
                    .uri(customersUrl + "/api/v1/customers/me")
                    .headers(headers -> {
                        RequestIds.forward(headers);
                        headers.set("X-User-Sub", customerSub);
                        headers.set("X-User-Roles", "CUSTOMER");
                    })
                    .retrieve()
                    .body(Profile.class));
        } catch (RestClientException ex) {
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Profile(String firstName, String lastName, String email) {
        public String fullName() {
            return (firstName + " " + lastName).trim();
        }
    }
}
