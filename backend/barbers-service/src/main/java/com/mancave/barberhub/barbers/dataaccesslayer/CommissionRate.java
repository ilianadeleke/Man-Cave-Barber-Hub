package com.mancave.barberhub.barbers.dataaccesslayer;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommissionRate {

    @Column(name = "barber_percentage",
            nullable = false,
            precision = 5,
            scale = 2)
    private BigDecimal barberPercentage;

    @Column(name = "shop_percentage",
            nullable = false,
            precision = 5,
            scale = 2)
    private BigDecimal shopPercentage;

    public CommissionRate(
            BigDecimal barberPercentage,
            BigDecimal shopPercentage
    ) {
        this.barberPercentage = barberPercentage;
        this.shopPercentage = shopPercentage;

        validateTotal();

        this.barberPercentage =
                barberPercentage.setScale(2, RoundingMode.UNNECESSARY);

        this.shopPercentage =
                shopPercentage.setScale(2, RoundingMode.UNNECESSARY);
    }

    public void validateTotal() {

        if (barberPercentage == null || shopPercentage == null) {
            throw new IllegalArgumentException(
                    "Commission percentages are required."
            );
        }

        BigDecimal hundred = new BigDecimal("100");

        if (barberPercentage.signum() < 0
                || shopPercentage.signum() < 0
                || barberPercentage.compareTo(hundred) > 0
                || shopPercentage.compareTo(hundred) > 0) {

            throw new IllegalArgumentException(
                    "Percentages must be between 0 and 100."
            );
        }

        BigDecimal total =
                barberPercentage.add(shopPercentage);

        if (total.compareTo(hundred) != 0) {
            throw new IllegalArgumentException(
                    "Commission percentages must total 100%."
            );
        }
    }

}
