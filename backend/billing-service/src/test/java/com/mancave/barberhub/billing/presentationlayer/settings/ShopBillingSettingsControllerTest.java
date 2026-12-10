package com.mancave.barberhub.billing.presentationlayer.settings;

import com.mancave.barberhub.billing.businesslayer.settings.ShopBillingSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShopBillingSettingsController.class)
class ShopBillingSettingsControllerTest {

    private static final String URL = "/api/v1/invoices/settings";

    private static final String VALID_BODY = """
            {
              "businessName": "Man Cave Barber Shop",
              "email": "owner@mancave.ca",
              "phone": "514-555-0123",
              "street": "123 Rue Saint-Denis",
              "city": "Montréal",
              "province": "QC",
              "postalCode": "H2X 1Y4",
              "gstNumber": "123456789RT0001",
              "qstNumber": "1234567890TQ0001",
              "gstRate": 5,
              "qstRate": 9.975,
              "invoicePrefix": "INV",
              "invoiceNote": "Thank you!"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShopBillingSettingsService settingsService;

    private static ShopBillingSettingsResponseDTO saved() {
        return new ShopBillingSettingsResponseDTO(
                "Man Cave Barber Shop", "owner@mancave.ca", "+15145550123",
                "123 Rue Saint-Denis", "Montréal", "QC", "H2X 1Y4",
                "123456789RT0001", "1234567890TQ0001",
                new BigDecimal("5.000"), new BigDecimal("9.975"),
                "INV", "Thank you!", Instant.parse("2026-12-09T21:00:00Z"));
    }

    @Test
    void get_returns204_beforeTheFirstSave() throws Exception {
        when(settingsService.get()).thenReturn(Optional.empty());

        mockMvc.perform(get(URL)).andExpect(status().isNoContent());
    }

    @Test
    void get_returnsTheSavedSettings() throws Exception {
        when(settingsService.get()).thenReturn(Optional.of(saved()));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gstNumber").value("123456789RT0001"))
                .andExpect(jsonPath("$.qstRate").value(9.975))
                .andExpect(jsonPath("$.phone").value("+15145550123"));
    }

    @Test
    void put_savesTheSettings_withTheAdminsId() throws Exception {
        when(settingsService.save(any(), eq("auth0|admin"))).thenReturn(saved());

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY)
                        .header("X-User-Sub", "auth0|admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Man Cave Barber Shop"));
    }

    @Test
    void put_refusesAnInvalidGstNumber() throws Exception {
        String body = VALID_BODY.replace("123456789RT0001", "12345RT0001");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.gstNumber").exists());
        verify(settingsService, never()).save(any(), any());
    }

    @Test
    void put_explainsTheGstFormat_inEnglish() throws Exception {
        String body = VALID_BODY.replace("123456789RT0001", "12345RT0001");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.gstNumber")
                        .value("Enter a GST number like 123456789RT0001 (9 digits, RT, 4 digits)."));
    }

    @Test
    void put_explainsTheErrors_inFrench() throws Exception {
        String body = VALID_BODY.replace("123456789RT0001", "12345RT0001")
                .replace("\"qstRate\": 9.975", "\"qstRate\": 105");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Accept-Language", "fr"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Certains champs sont invalides."))
                .andExpect(jsonPath("$.fieldErrors.gstNumber")
                        .value("Entrez un numéro de TPS comme 123456789RT0001 (9 chiffres, RT, 4 chiffres)."))
                .andExpect(jsonPath("$.fieldErrors.qstRate")
                        .value("Entrez un taux entre 0 et 100, avec au plus 3 décimales."));
    }

    @Test
    void put_refusesAnInvalidQstNumber() throws Exception {
        String body = VALID_BODY.replace("1234567890TQ0001", "123456789RT0001X");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.qstNumber").exists());
    }

    @Test
    void put_refusesATaxRateAbove100() throws Exception {
        String body = VALID_BODY.replace("\"gstRate\": 5", "\"gstRate\": 105");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.gstRate").exists());
    }

    @Test
    void put_refusesANegativeTaxRate() throws Exception {
        String body = VALID_BODY.replace("\"qstRate\": 9.975", "\"qstRate\": -1");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.qstRate").exists());
    }

    @Test
    void put_refusesATaxRateWithTooManyDecimals() throws Exception {
        String body = VALID_BODY.replace("\"qstRate\": 9.975", "\"qstRate\": 9.9751");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.qstRate").exists());
    }

    @Test
    void put_refusesAPhoneNumberWithNoDigits() throws Exception {
        String body = VALID_BODY.replace("514-555-0123", "----------");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.phone")
                        .value("Enter a valid phone number, for example 514-555-0123."));
        verify(settingsService, never()).save(any(), any());
    }

    @Test
    void put_refusesAPhoneNumberThatIsTooLong() throws Exception {
        String body = VALID_BODY.replace("514-555-0123", "+1234567890123456789");

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    @Test
    void put_refusesMissingFields() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.businessName").exists())
                .andExpect(jsonPath("$.fieldErrors.gstRate").exists());
    }
}
