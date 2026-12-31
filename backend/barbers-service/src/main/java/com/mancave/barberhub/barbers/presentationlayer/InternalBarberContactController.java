package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.BarberIdentifier;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * CUST-06: appointments-service reads a barber's email to tell them about a cancellation.
 * Internal endpoint: not routed by the public gateway. Fails closed without the shared key, like SHOP-02.
 */
@RestController
@RequestMapping("/internal/barbers")
public class InternalBarberContactController {

    private final BarberRepository repository;
    private final String key;

    public InternalBarberContactController(BarberRepository repository,
                                           @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.repository = repository;
        this.key = key;
    }

    @GetMapping("/{barberId}/contact")
    public ResponseEntity<BarberContact> contact(
            @RequestHeader(value = "X-Shop02-Key", required = false) String supplied,
            @PathVariable UUID barberId) {
        if (key.isBlank()) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        if (!validKey(supplied)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return repository.findById(new BarberIdentifier(barberId))
                .map(barber -> ResponseEntity.ok(new BarberContact(barberId, barber.getFirstName(),
                        barber.getContactInfo().getEmail())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private boolean validKey(String supplied) {
        return supplied != null && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8));
    }

    public record BarberContact(UUID barberId, String firstName, String email) { }
}
