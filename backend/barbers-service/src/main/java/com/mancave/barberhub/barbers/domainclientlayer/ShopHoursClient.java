package com.mancave.barberhub.barbers.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mancave.barberhub.barbers.utils.exceptions.ShopHoursUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalTime;
import java.util.List;

@Component
public class ShopHoursClient {

    private static final String UNAVAILABLE = "error.availability.shopHoursUnavailable";

    private final RestClient client;
    private final String appointmentsUrl;

    public ShopHoursClient(@Value("${APPOINTMENTS_SERVICE_URL:http://localhost:7004}") String appointmentsUrl) {
        this.appointmentsUrl = appointmentsUrl;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public List<ShopDay> getWeeklyHours() {
        try {
            Schedule schedule = client.get().uri(appointmentsUrl + "/api/v1/shop-hours")
                    .retrieve().body(Schedule.class);
            if (schedule == null || schedule.weeklyHours() == null) {
                throw new ShopHoursUnavailableException(UNAVAILABLE);
            }
            return schedule.weeklyHours();
        } catch (RestClientException ex) {
            throw new ShopHoursUnavailableException(UNAVAILABLE);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Schedule(List<ShopDay> weeklyHours) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ShopDay(int dayOfWeek, LocalTime openTime, LocalTime closeTime, boolean closed) { }
}
