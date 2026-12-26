package com.mancave.barberhub.billing.presentationlayer.settings;

public record ShopInfoResponseDTO(
        String businessName,
        String phone,
        String street,
        String city,
        String province,
        String postalCode) {

    public static ShopInfoResponseDTO from(ShopBillingSettingsResponseDTO settings) {
        return new ShopInfoResponseDTO(settings.businessName(), settings.phone(),
                settings.street(), settings.city(), settings.province(), settings.postalCode());
    }
}
