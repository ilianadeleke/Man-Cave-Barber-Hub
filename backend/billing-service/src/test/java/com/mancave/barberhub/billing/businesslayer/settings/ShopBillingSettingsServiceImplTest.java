package com.mancave.barberhub.billing.businesslayer.settings;

import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettings;
import com.mancave.barberhub.billing.dataaccesslayer.settings.ShopBillingSettingsRepository;
import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsRequestDTO;
import com.mancave.barberhub.billing.presentationlayer.settings.ShopBillingSettingsResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShopBillingSettingsServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-09T21:00:00Z");

    private ShopBillingSettingsRepository repository;
    private ShopBillingSettingsServiceImpl service;

    static ShopBillingSettingsRequestDTO validRequest() {
        return new ShopBillingSettingsRequestDTO(
                "  Man Cave Barber Shop ", "Owner@ManCave.ca", "514-555-0123",
                "123 Rue Saint-Denis", "Montréal", "qc", "h2x1y4",
                "123456789 rt 0001", "1234567890tq0001",
                new BigDecimal("5"), new BigDecimal("9.975"),
                new BigDecimal("60"), "inv", "  ");
    }

    @BeforeEach
    void setUp() {
        repository = mock(ShopBillingSettingsRepository.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        service = new ShopBillingSettingsServiceImpl(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void get_isEmpty_beforeTheFirstSave() {
        when(repository.findById(1)).thenReturn(Optional.empty());

        assertThat(service.get()).isEmpty();
    }

    @Test
    void save_createsTheSingleRow_andNormalizesTheValues() {
        when(repository.findById(1)).thenReturn(Optional.empty());

        ShopBillingSettingsResponseDTO saved = service.save(validRequest(), "auth0|admin");

        assertThat(saved.businessName()).isEqualTo("Man Cave Barber Shop");
        assertThat(saved.email()).isEqualTo("owner@mancave.ca");
        assertThat(saved.province()).isEqualTo("QC");
        assertThat(saved.postalCode()).isEqualTo("H2X 1Y4");
        assertThat(saved.gstNumber()).isEqualTo("123456789RT0001");
        assertThat(saved.qstNumber()).isEqualTo("1234567890TQ0001");
        assertThat(saved.gstRate()).isEqualByComparingTo("5.000");
        assertThat(saved.qstRate()).isEqualByComparingTo("9.975");
        assertThat(saved.invoicePrefix()).isEqualTo("INV");
        assertThat(saved.invoiceNote()).isNull();
        assertThat(saved.updatedAt()).isEqualTo(NOW);
        verify(repository).save(any(ShopBillingSettings.class));
    }

    @Test
    void save_givesTheShopTheRestOfTheSplit() {
        when(repository.findById(1)).thenReturn(Optional.empty());

        ShopBillingSettingsResponseDTO saved = service.save(validRequest(), null);

        assertThat(saved.barberPercentage()).isEqualByComparingTo("60.00");
        assertThat(saved.shopPercentage()).isEqualByComparingTo("40.00");
    }

    @Test
    void save_updatesTheExistingRow() {
        ShopBillingSettings existing = new ShopBillingSettings();
        existing.setBusinessName("Old name");
        existing.setUpdatedBy("auth0|someone-else");
        when(repository.findById(1)).thenReturn(Optional.of(existing));

        service.save(validRequest(), "auth0|admin");

        assertThat(existing.getId()).isEqualTo(1);
        assertThat(existing.getBusinessName()).isEqualTo("Man Cave Barber Shop");
        assertThat(existing.getUpdatedBy()).isEqualTo("auth0|admin");
    }

    @Test
    void normalizePostalCode_acceptsDashesAndLowercase() {
        assertThat(ShopBillingSettingsServiceImpl.normalizePostalCode("h2x-1y4")).isEqualTo("H2X 1Y4");
        assertThat(ShopBillingSettingsServiceImpl.normalizePostalCode("H2X 1Y4")).isEqualTo("H2X 1Y4");
    }
}
