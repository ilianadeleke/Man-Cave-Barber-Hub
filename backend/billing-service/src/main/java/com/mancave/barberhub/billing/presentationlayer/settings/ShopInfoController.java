package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.businesslayer.settings.ShopBillingSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices/shop-info")
@RequiredArgsConstructor
public class ShopInfoController {

    private final ShopBillingSettingsService settingsService;

    @GetMapping
    public ResponseEntity<ShopInfoResponseDTO> get() {
        return settingsService.get()
                .map(ShopInfoResponseDTO::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
