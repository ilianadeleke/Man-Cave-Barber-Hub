package com.mancave.barberhub.billing.businesslayer.invoices;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceTotalsTest {

    @ParameterizedTest
    @CsvSource({
            "30, 1.50, 2.99, 34.49",
            "35, 1.75, 3.49, 40.24",
            "45, 2.25, 4.49, 51.74",
            "30.10, 1.51, 3.00, 34.61",
            "0, 0.00, 0.00, 0.00"})
    void taxesAreEachRoundedToTheCent(BigDecimal price, BigDecimal gst, BigDecimal qst, BigDecimal total) {
        InvoiceTotals totals = InvoiceTotals.of(price, new BigDecimal("5.000"), new BigDecimal("9.975"));

        assertThat(totals.gst()).isEqualTo(gst);
        assertThat(totals.qst()).isEqualTo(qst);
        assertThat(totals.total()).isEqualTo(total);
    }
}
