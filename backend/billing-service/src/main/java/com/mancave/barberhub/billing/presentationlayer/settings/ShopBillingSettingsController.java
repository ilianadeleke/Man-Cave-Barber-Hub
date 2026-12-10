package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.businesslayer.settings.ShopBillingSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin only: the gateway checks the ADMIN role for /api/v1/invoices/settings. */
@RestController
@RequestMapping("/api/v1/invoices/settings")
@RequiredArgsConstructor
public class ShopBillingSettingsController {

    private final ShopBillingSettingsService settingsService;

    /** 204 until the admin saves the billing information for the first time. */
    @GetMapping
    public ResponseEntity<ShopBillingSettingsResponseDTO> get() {
        return settingsService.get()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PutMapping
    public ShopBillingSettingsResponseDTO save(
            @Valid @RequestBody ShopBillingSettingsRequestDTO request,
            @RequestHeader(value = "X-User-Sub", required = false) String userSub) {
        return settingsService.save(request, userSub);
    }
}
