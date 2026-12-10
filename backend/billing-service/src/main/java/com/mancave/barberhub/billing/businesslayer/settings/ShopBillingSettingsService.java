package com.mancave.barberhub.billing.businesslayer.settings;

import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsRequestDTO;
import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsResponseDTO;

import java.util.Optional;

public interface ShopBillingSettingsService {

    /** Empty until the admin saves the billing information once. */
    Optional<ShopBillingSettingsResponseDTO> get();

    /** Creates or replaces the shop's billing information. */
    ShopBillingSettingsResponseDTO save(ShopBillingSettingsRequestDTO request, String updatedBy);
}
