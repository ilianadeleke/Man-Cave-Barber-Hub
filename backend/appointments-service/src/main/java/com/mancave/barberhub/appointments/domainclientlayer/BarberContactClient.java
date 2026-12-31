package com.mancave.barberhub.appointments.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;


@Slf4j
@Component
public class BarberContactClient {

    static final String KEY_HEADER = "X-Shop02-Key";

    private final RestClient client;
    private final String barbersUrl;
    private final String key;

    public BarberContactClient(@Value("${BARBERS_SERVICE_URL:http://localhost:7002}") String barbersUrl,
                               @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.barbersUrl = barbersUrl;
        this.key = key;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }


    public Optional<BarberContact> findContact(UUID barberId) {
        if (key.isBlank()) {
            log.warn("SHOP02_INTERNAL_KEY is not set: can't look up the email of barber {}", barberId);
            return Optional.empty();
        }
        try {
            BarberContact contact = client.get()
                    .uri(barbersUrl + "/internal/barbers/{barberId}/contact", barberId)
                    .header(KEY_HEADER, key)
                    .headers(RequestIds::forward)
                    .retrieve()
                    .body(BarberContact.class);
            return Optional.ofNullable(contact).filter(c -> c.email() != null && !c.email().isBlank());
        } catch (RestClientException ex) {
            log.warn("Couldn't look up the email of barber {}: {}", barberId, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BarberContact(UUID barberId, String firstName, String email) { }
}
