package com.mancave.barberhub.appointments.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Component
public class BillingClient {

    private final RestClient client;
    private final String billingUrl;
    private final String key;

    public BillingClient(@Value("${BILLING_SERVICE_URL:http://localhost:7005}") String billingUrl,
                         @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.billingUrl = billingUrl;
        this.key = key;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(15000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public void createInvoice(InvoiceRequest request) {
        client.post()
                .uri(billingUrl + "/internal/invoices")
                .headers(headers -> {
                    RequestIds.forward(headers);
                    headers.set("X-Shop02-Key", key);
                    headers.set(HttpHeaders.ACCEPT_LANGUAGE, LocaleContextHolder.getLocale().toLanguageTag());
                })
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    public record InvoiceRequest(UUID appointmentId, String customerSub, String customerName, String customerEmail,
                                 @JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate date,
                                 @JsonFormat(pattern = "HH:mm:ss") LocalTime startTime, int durationMinutes,
                                 String barberName, String serviceName, BigDecimal price) { }
}
