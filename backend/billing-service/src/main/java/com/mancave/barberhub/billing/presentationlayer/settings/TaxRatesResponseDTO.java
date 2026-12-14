package com.mancave.barberhub.billing.presentationlayer.settings;

import java.math.BigDecimal;

public record TaxRatesResponseDTO(BigDecimal gstRate, BigDecimal qstRate) {

    public static TaxRatesResponseDTO from(ShopBillingSettingsResponseDTO settings) {
        return new TaxRatesResponseDTO(settings.gstRate(), settings.qstRate());
    }
}
