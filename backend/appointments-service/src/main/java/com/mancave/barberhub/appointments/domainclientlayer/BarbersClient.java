package com.mancave.barberhub.appointments.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mancave.barberhub.appointments.utils.exceptions.DependencyUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Component
public class BarbersClient {

    static final String UNAVAILABLE = "error.slots.unavailable";

    private final RestClient client;
    private final String barbersUrl;

    public BarbersClient(@Value("${BARBERS_SERVICE_URL:http://localhost:7002}") String barbersUrl) {
        this.barbersUrl = barbersUrl;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    // Public endpoint: active barbers who offer the service, sorted by name.
    public List<Barber> getActiveBarbers(UUID serviceId) {
        try {
            Barber[] barbers = client.get()
                    .uri(barbersUrl + "/api/v1/barbers/active?serviceId={serviceId}", serviceId)
                    .headers(RequestIds::forward)
                    .retrieve()
                    .body(Barber[].class);
            return barbers == null ? List.of() : List.of(barbers);
        } catch (RestClientException ex) {
            throw new DependencyUnavailableException(UNAVAILABLE);
        }
    }

    // barbers-service checks the customer's own token, so it is passed on as received.
    public Availability getAvailability(UUID barberId, String authorization) {
        try {
            Availability availability = client.get()
                    .uri(barbersUrl + "/api/v1/barbers/{barberId}/availability", barberId)
                    .headers(headers -> {
                        RequestIds.forward(headers);
                        if (authorization != null) {
                            headers.set(HttpHeaders.AUTHORIZATION, authorization);
                        }
                    })
                    .retrieve()
                    .body(Availability.class);
            if (availability == null || availability.weeklyHours() == null) {
                throw new DependencyUnavailableException(UNAVAILABLE);
            }
            return availability;
        } catch (RestClientException ex) {
            throw new DependencyUnavailableException(UNAVAILABLE);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Barber(UUID barberId, String firstName, String lastName) {
        public String fullName() {
            return (firstName + " " + lastName).trim();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Availability(UUID barberId, List<WorkingDay> weeklyHours, List<TimeOff> timeOff) {
        public List<TimeOff> timeOffOrEmpty() {
            return timeOff == null ? List.of() : timeOff;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WorkingDay(int dayOfWeek, boolean working, LocalTime startTime, LocalTime endTime,
                             LocalTime breakStart, LocalTime breakEnd) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TimeOff(LocalDate startDate, LocalDate endDate, boolean fullDay,
                          LocalTime startTime, LocalTime endTime) {
        public boolean covers(LocalDate date) {
            return !date.isBefore(startDate) && !date.isAfter(endDate);
        }
    }
}
