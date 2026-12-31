package com.mancave.barberhub.billing.domainclientlayer;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailMessage;
import com.mancave.barberhub.billing.businesslayer.invoices.EmailNotSentException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Base64;
import java.util.List;

@Component
public class ResendClient {

    private final RestClient client;
    private final String apiUrl;
    private final String apiKey;
    private final String fromEmail;

    public ResendClient(@Value("${RESEND_API_URL:https://api.resend.com}") String apiUrl,
                        @Value("${RESEND_API_KEY:}") String apiKey,
                        @Value("${RESEND_FROM_EMAIL:onboarding@resend.dev}") String fromEmail) {
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);
        this.client = RestClient.builder().requestFactory(new BufferingClientHttpRequestFactory(factory)).build();
    }

    public void send(EmailMessage message) {
        if (apiKey.isBlank()) {
            throw new EmailNotSentException("RESEND_API_KEY is not set");
        }
        try {
            client.post()
                    .uri(apiUrl + "/emails")
                    .headers(headers -> {
                        headers.setBearerAuth(apiKey);
                        headers.set("Idempotency-Key", message.idempotencyKey());
                        headers.set("User-Agent", "man-cave-barber-hub");
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new Email(sender(message.fromName()), List.of(message.to()), message.replyTo(),
                            message.subject(), message.html(), message.text(),
                            List.of(new Attachment(message.attachmentName(),
                                    Base64.getEncoder().encodeToString(message.attachment())))))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new EmailNotSentException("Resend answered " + ex.getStatusCode().value());
        } catch (RestClientException ex) {
            throw new EmailNotSentException("Resend could not be reached");
        }
    }

    private String sender(String name) {
        return "\"%s\" <%s>".formatted(name.replaceAll("[\"\\\\<>\\r\\n]", ""), fromEmail);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Email(String from, List<String> to, @JsonProperty("reply_to") String replyTo, String subject,
                 String html, String text, List<Attachment> attachments) { }

    record Attachment(String filename, String content) { }
}
