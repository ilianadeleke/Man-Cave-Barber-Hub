package com.mancave.barberhub.billing.presentationlayer.settings;

import java.math.BigDecimal;

/** The shop's tax rates in percent. Public, so the services page can show them. */
public record TaxRatesResponseDTO(BigDecimal gstRate, BigDecimal qstRate) {

    public static TaxRatesResponseDTO from(ShopBillingSettingsResponseDTO settings) {
        return new TaxRatesResponseDTO(settings.gstRate(), settings.qstRate());
    }
}
