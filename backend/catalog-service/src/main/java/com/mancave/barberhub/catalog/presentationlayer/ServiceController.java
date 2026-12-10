package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.businesslayer.CatalogService;
import com.mancave.barberhub.catalog.utils.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class ServiceController {

    private final CatalogService catalogService;

    @GetMapping
    public ResponseEntity<List<ServiceResponseModel>> getActiveServices() {
        return ResponseEntity.ok(catalogService.getActiveServices());
    }

    @GetMapping("/all")
    public ResponseEntity<List<ServiceResponseModel>> getAllServices(AuthenticatedUser user) {
        return ResponseEntity.ok(catalogService.getAllServices(user));
    }

    @PostMapping
    public ResponseEntity<ServiceResponseModel> addService(
            AuthenticatedUser user,
            @Valid @RequestBody ServiceRequestModel request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.addService(user, request));
    }

    @PutMapping("/{serviceId}")
    public ResponseEntity<ServiceResponseModel> updateService(
            AuthenticatedUser user,
            @PathVariable UUID serviceId,
            @Valid @RequestBody ServiceRequestModel request) {
        return ResponseEntity.ok(catalogService.updateService(user, serviceId, request));
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<Void> deactivateService(AuthenticatedUser user, @PathVariable UUID serviceId) {
        catalogService.deactivateService(user, serviceId);
        return ResponseEntity.noContent().build();
    }
}