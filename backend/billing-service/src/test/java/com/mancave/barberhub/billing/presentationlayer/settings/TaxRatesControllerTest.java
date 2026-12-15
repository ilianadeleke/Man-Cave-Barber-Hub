package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.businesslayer.settings.ShopBillingSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaxRatesController.class)
class TaxRatesControllerTest {

    private static final String URL = "/api/v1/invoices/tax-rates";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShopBillingSettingsService settingsService;

    @Test
    void get_returnsOnlyTheSavedTaxRates() throws Exception {
        when(settingsService.get()).thenReturn(Optional.of(new ShopBillingSettingsResponseDTO(
                "Man Cave Barber Shop", "owner@mancave.ca", "+15145550123",
                "123 Rue Saint-Denis", "Montréal", "QC", "H2X 1Y4",
                "123456789RT0001", "1234567890TQ0001",
                new BigDecimal("5.000"), new BigDecimal("9.975"),
                "INV", "Thank you!", Instant.parse("2026-12-09T21:00:00Z"))));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gstRate").value(5.000))
                .andExpect(jsonPath("$.qstRate").value(9.975))
                .andExpect(jsonPath("$.gstNumber").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void get_beforeTheFirstSave_returns204() throws Exception {
        when(settingsService.get()).thenReturn(Optional.empty());

        mockMvc.perform(get(URL))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

}
