package com.mancave.barberhub.billing.businesslayer.invoices;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record InvoiceTotals(BigDecimal subtotal, BigDecimal gst, BigDecimal qst, BigDecimal total) {

    private static final int CENTS = 2;

    public static InvoiceTotals of(BigDecimal price, BigDecimal gstRate, BigDecimal qstRate) {
        BigDecimal subtotal = price.setScale(CENTS, RoundingMode.HALF_UP);
        BigDecimal gst = tax(subtotal, gstRate);
        BigDecimal qst = tax(subtotal, qstRate);
        return new InvoiceTotals(subtotal, gst, qst, subtotal.add(gst).add(qst));
    }

    private static BigDecimal tax(BigDecimal subtotal, BigDecimal rate) {
        return subtotal.multiply(rate).movePointLeft(2).setScale(CENTS, RoundingMode.HALF_UP);
    }
}
