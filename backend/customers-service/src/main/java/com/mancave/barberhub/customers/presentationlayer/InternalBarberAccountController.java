package com.mancave.barberhub.customers.presentationlayer;

import com.mancave.barberhub.customers.businesslayer.BarberAccountProvisioningService;
import com.mancave.barberhub.customers.dataaccesslayer.LanguageEnum;
import com.mancave.barberhub.customers.utils.sanitization.RawInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/** Internal endpoint: not routed by the public gateway. Fail closed if the key is absent. */
@RestController
@RequestMapping("/internal/barber-accounts")
public class InternalBarberAccountController {
    private final BarberAccountProvisioningService service;
    private final String key;

    public InternalBarberAccountController(BarberAccountProvisioningService service,
            @Value("${SHOP02_INTERNAL_KEY:}") String key) {
        this.service = service;
        this.key = key;
    }

    @PostMapping
    public ResponseEntity<BarberAccountProvisioningService.Result> provision(
            @RequestHeader(value = "X-Shop02-Key", required = false) String supplied,
            @Valid @RequestBody Request request) {
        if (key.isBlank()) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        if (!validKey(supplied)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.provision(request.barberId(),
                request.email(), request.firstName(), request.lastName(), request.language()));
    }

    @PostMapping("/resolve")
    public ResponseEntity<ProfileLink> resolve(
            @RequestHeader(value = "X-Shop02-Key", required = false) String supplied,
            @Valid @RequestBody ProfileLookup request) {
        if (key.isBlank()) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        if (!validKey(supplied)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return service.findLinkedBarberId(request.auth0UserId())
                .map(id -> ResponseEntity.ok(new ProfileLink(id)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private boolean validKey(String supplied) {
        return supplied != null && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8));
    }

    public record ProfileLookup(@RawInput @NotBlank @Size(max = 128) @Pattern(regexp = "[^\\p{Cntrl}\\s]+") String auth0UserId) { }
    public record ProfileLink(UUID barberId) { }

    public record Request(@NotNull UUID barberId, @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 100) String firstName, @NotBlank @Size(max = 100) String lastName,
            LanguageEnum language) { }
}
