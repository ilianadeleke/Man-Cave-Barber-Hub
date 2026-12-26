package com.mancave.barberhub.billing.dataaccesslayer.settings;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the Flyway migration on H2 (test application.yml) and checks the table's constraints. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ShopBillingSettingsRepositoryTest {

    @Autowired
    private ShopBillingSettingsRepository repository;

    private static ShopBillingSettings settings(BigDecimal qstRate) {
        ShopBillingSettings s = new ShopBillingSettings();
        s.setBusinessName("Man Cave Barber Shop");
        s.setEmail("owner@mancave.ca");
        s.setPhone("+15145550123");
        s.setStreet("123 Rue Saint-Denis");
        s.setCity("Montréal");
        s.setProvince("QC");
        s.setPostalCode("H2X 1Y4");
        s.setGstNumber("123456789RT0001");
        s.setQstNumber("1234567890TQ0001");
        s.setGstRate(new BigDecimal("5.000"));
        s.setQstRate(qstRate);
        s.setInvoicePrefix("INV");
        s.setUpdatedAt(Instant.parse("2026-12-09T21:00:00Z"));
        return s;
    }

    @Test
    void startsWithTheShopAddress_andNoTaxNumbers() {
        ShopBillingSettings seeded = repository.findById(ShopBillingSettings.SINGLETON_ID).orElseThrow();

        assertThat(seeded.getStreet()).isEqualTo("3678 Ch. de Chambly");
        assertThat(seeded.getCity()).isEqualTo("Longueuil");
        assertThat(seeded.getPostalCode()).isEqualTo("J4L 1N8");
        assertThat(seeded.getPhone()).isEqualTo("+15146042040");
        assertThat(seeded.getQstRate()).isEqualByComparingTo("9.975");
        assertThat(seeded.getInvoicePrefix()).isEqualTo("INV-");
        assertThat(seeded.getEmail()).isNull();
        assertThat(seeded.getGstNumber()).isNull();
        assertThat(seeded.getQstNumber()).isNull();
    }

    @Test
    void savesAndReadsTheSingleRow() {
        repository.saveAndFlush(settings(new BigDecimal("9.975")));

        ShopBillingSettings found = repository.findById(ShopBillingSettings.SINGLETON_ID).orElseThrow();
        assertThat(found.getQstRate()).isEqualByComparingTo("9.975");
        assertThat(found.getPhone()).isEqualTo("+15145550123");
    }

    @Test
    void refusesARateAbove100() {
        ShopBillingSettings bad = settings(new BigDecimal("105.000"));

        assertThatThrownBy(() -> repository.saveAndFlush(bad))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesASecondRow() {
        ShopBillingSettings second = settings(new BigDecimal("9.975"));
        second.setId(2);

        assertThatThrownBy(() -> repository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
