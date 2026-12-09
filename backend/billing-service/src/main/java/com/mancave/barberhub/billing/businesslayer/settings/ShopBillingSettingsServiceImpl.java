package com.mancave.barberhub.billing.businesslayer.settings;

import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettings;
import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettingsRepository;
import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsRequestDTO;
import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopBillingSettingsServiceImpl implements ShopBillingSettingsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ShopBillingSettingsRepository repository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Optional<ShopBillingSettingsResponseDTO> get() {
        return repository.findById(ShopBillingSettings.SINGLETON_ID).map(ShopBillingSettingsResponseDTO::from);
    }

    @Override
    @Transactional
    public ShopBillingSettingsResponseDTO save(ShopBillingSettingsRequestDTO request, String updatedBy) {
        ShopBillingSettings settings = repository.findById(ShopBillingSettings.SINGLETON_ID)
                .orElseGet(ShopBillingSettings::new);

        settings.setBusinessName(request.businessName().trim());
        settings.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        settings.setPhone(request.phone().trim());
        settings.setStreet(request.street().trim());
        settings.setCity(request.city().trim());
        settings.setProvince(request.province().trim().toUpperCase(Locale.ROOT));
        settings.setPostalCode(normalizePostalCode(request.postalCode()));
        settings.setGstNumber(compactUpper(request.gstNumber()));
        settings.setQstNumber(compactUpper(request.qstNumber()));
        settings.setGstRate(request.gstRate().setScale(3, RoundingMode.UNNECESSARY));
        settings.setQstRate(request.qstRate().setScale(3, RoundingMode.UNNECESSARY));

        BigDecimal barber = request.barberPercentage().setScale(2, RoundingMode.UNNECESSARY);
        settings.setBarberPercentage(barber);
        settings.setShopPercentage(HUNDRED.subtract(barber).setScale(2, RoundingMode.UNNECESSARY));

        settings.setInvoicePrefix(request.invoicePrefix().trim().toUpperCase(Locale.ROOT));
        String note = request.invoiceNote();
        settings.setInvoiceNote(note == null || note.isBlank() ? null : note.trim());

        settings.setUpdatedAt(Instant.now(clock));
        settings.setUpdatedBy(updatedBy);

        ShopBillingSettings saved = repository.save(settings);
        log.info("Shop billing information saved by {}", updatedBy);
        return ShopBillingSettingsResponseDTO.from(saved);
    }

    /** "h2x1y4" or "H2X-1Y4" becomes "H2X 1Y4". */
    static String normalizePostalCode(String postalCode) {
        String compact = compactUpper(postalCode).replace("-", "");
        return compact.substring(0, 3) + " " + compact.substring(3);
    }

    private static String compactUpper(String value) {
        return value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}
