package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.businesslayer.settings.ShopBillingSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public, read-only copy of the tax rates the admin saves in the billing settings.
 * Only the rates are returned: the rest of the settings stays admin only.
 */
@RestController
@RequestMapping("/api/v1/invoices/tax-rates")
@RequiredArgsConstructor
public class TaxRatesController {

    private final ShopBillingSettingsService settingsService;

    /** 204 until the admin saves the billing information for the first time. */
    @GetMapping
    public ResponseEntity<TaxRatesResponseDTO> get() {
        return settingsService.get()
                .map(TaxRatesResponseDTO::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
