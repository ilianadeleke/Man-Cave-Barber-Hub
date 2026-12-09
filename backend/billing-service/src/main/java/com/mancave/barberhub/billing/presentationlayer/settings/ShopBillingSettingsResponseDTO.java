package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettings;

import java.math.BigDecimal;
import java.time.Instant;

public record ShopBillingSettingsResponseDTO(
        String businessName,
        String email,
        String phone,
        String street,
        String city,
        String province,
        String postalCode,
        String gstNumber,
        String qstNumber,
        BigDecimal gstRate,
        BigDecimal qstRate,
        BigDecimal barberPercentage,
        BigDecimal shopPercentage,
        String invoicePrefix,
        String invoiceNote,
        Instant updatedAt) {

    public static ShopBillingSettingsResponseDTO from(ShopBillingSettings s) {
        return new ShopBillingSettingsResponseDTO(
                s.getBusinessName(), s.getEmail(), s.getPhone(),
                s.getStreet(), s.getCity(), s.getProvince(), s.getPostalCode(),
                s.getGstNumber(), s.getQstNumber(), s.getGstRate(), s.getQstRate(),
                s.getBarberPercentage(), s.getShopPercentage(),
                s.getInvoicePrefix(), s.getInvoiceNote(), s.getUpdatedAt());
    }
}
