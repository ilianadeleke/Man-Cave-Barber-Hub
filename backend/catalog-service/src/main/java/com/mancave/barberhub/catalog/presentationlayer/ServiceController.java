package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.businesslayer.CatalogService;
import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class ServiceController {

    private final CatalogService catalogService;

    /** Public: active services sorted by category then name, optionally for one category. */
    @GetMapping
    public ResponseEntity<List<ServiceResponseModel>> getActiveServices(
            @RequestParam(required = false) ServiceCategoryEnum category) {
        return ResponseEntity.ok(catalogService.getActiveServices(category));
    }

    /** Public: one active service; 404 when it is unknown or inactive. */
    @GetMapping("/{serviceId}")
    public ResponseEntity<ServiceResponseModel> getActiveService(@PathVariable UUID serviceId) {
        return ResponseEntity.ok(catalogService.getActiveService(serviceId));
    }

    @GetMapping("/all")
    public ResponseEntity<List<ServiceResponseModel>> getAllServices() {
        return ResponseEntity.ok(catalogService.getAllServices());
    }

    @PostMapping
    public ResponseEntity<ServiceResponseModel> addService(@Valid @RequestBody ServiceRequestModel request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.addService(request));
    }

    @PutMapping("/{serviceId}")
    public ResponseEntity<ServiceResponseModel> updateService(
            @PathVariable UUID serviceId,
            @Valid @RequestBody ServiceRequestModel request) {
        return ResponseEntity.ok(catalogService.updateService(serviceId, request));
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<Void> deactivateService(@PathVariable UUID serviceId) {
        catalogService.deactivateService(serviceId);
        return ResponseEntity.noContent().build();
    }
}
