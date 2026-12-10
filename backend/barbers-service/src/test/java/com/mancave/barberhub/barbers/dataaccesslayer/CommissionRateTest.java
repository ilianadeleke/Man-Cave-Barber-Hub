
package com.mancave.barberhub.barbers.dataaccesslayer;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CommissionRateTest {

    @Test
    void shouldAcceptValidCommissionRate() {

        CommissionRate rate = new CommissionRate(
                new BigDecimal("60"),
                new BigDecimal("40")
        );

        assertEquals(
                new BigDecimal("60.00"),
                rate.getBarberPercentage()
        );

        assertEquals(
                new BigDecimal("40.00"),
                rate.getShopPercentage()
        );
    }

    @Test
    void shouldRejectCommissionBelow100() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CommissionRate(
                        new BigDecimal("60"),
                        new BigDecimal("30")
                )
        );
    }

    @Test
    void shouldRejectCommissionAbove100() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CommissionRate(
                        new BigDecimal("80"),
                        new BigDecimal("40")
                )
        );
    }

    @Test
    void shouldRejectNegativeCommission() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CommissionRate(
                        new BigDecimal("-10"),
                        new BigDecimal("110")
                )
        );
    }

    @Test
    void shouldAccept100PercentBarberCommission() {

        assertDoesNotThrow(
                () -> new CommissionRate(
                        new BigDecimal("100"),
                        BigDecimal.ZERO
                )
        );
    }

    @Test
    void shouldRejectMissingCommission() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CommissionRate(
                        null,
                        new BigDecimal("40")
                )
        );
    }
}
