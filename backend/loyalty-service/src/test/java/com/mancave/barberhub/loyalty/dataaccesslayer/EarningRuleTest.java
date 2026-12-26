package com.mancave.barberhub.loyalty.dataaccesslayer;

import com.mancave.barberhub.loyalty.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EarningRuleTest {

    private static final Instant NOW = Instant.parse("2026-12-25T15:00:00Z");

    @Test
    void create_keepsTheMethodPointsAndWhoChangedIt() {
        EarningRule rule = EarningRule.create(EarningMethod.DOLLAR, 2, NOW, "auth0|admin");

        assertThat(rule.getId()).isEqualTo(EarningRule.SINGLETON_ID);
        assertThat(rule.getMethod()).isEqualTo(EarningMethod.DOLLAR);
        assertThat(rule.getPoints()).isEqualTo(2);
        assertThat(rule.getUpdatedAt()).isEqualTo(NOW);
        assertThat(rule.getUpdatedBy()).isEqualTo("auth0|admin");
    }

    @Test
    void pointsFor_perVisit_ignoresTheAmountSpent() {
        EarningRule rule = EarningRule.create(EarningMethod.VISIT, 10, NOW, null);

        assertThat(rule.pointsFor(new BigDecimal("80.00"))).isEqualTo(10);
        assertThat(rule.pointsFor(null)).isEqualTo(10);
    }

    @Test
    void pointsFor_perDollar_countsOnlyWholeDollars() {
        EarningRule rule = EarningRule.create(EarningMethod.DOLLAR, 2, NOW, null);

        assertThat(rule.pointsFor(new BigDecimal("34.99"))).isEqualTo(68);
        assertThat(rule.pointsFor(new BigDecimal("0.50"))).isZero();
    }

    @Test
    void pointsFor_perDollar_withNoAmount_isZero() {
        EarningRule rule = EarningRule.create(EarningMethod.DOLLAR, 2, NOW, null);

        assertThat(rule.pointsFor(null)).isZero();
        assertThat(rule.pointsFor(new BigDecimal("-5.00"))).isZero();
    }

    @Test
    void pointsFor_perDollar_withAHugeAmount_isCappedInsteadOfOverflowing() {
        EarningRule rule = EarningRule.create(EarningMethod.DOLLAR, 1000, NOW, null);

        assertThat(rule.pointsFor(new BigDecimal("999999.99"))).isEqualTo(999_999_000);
        assertThat(rule.pointsFor(new BigDecimal("5000000.00"))).isEqualTo(Integer.MAX_VALUE);
        assertThat(rule.pointsFor(new BigDecimal("1E+30"))).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void change_withoutMethod_isRefused() {
        assertThatThrownBy(() -> EarningRule.create(null, 10, NOW, null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.method.required");
    }

    @Test
    void change_withoutPoints_isRefused() {
        assertThatThrownBy(() -> EarningRule.create(EarningMethod.VISIT, null, NOW, null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.points.required");
    }

    @Test
    void change_withPointsOutOfRange_isRefused() {
        assertThatThrownBy(() -> EarningRule.create(EarningMethod.VISIT, 0, NOW, null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.points.range");
        assertThatThrownBy(() -> EarningRule.create(EarningMethod.VISIT, 1001, NOW, null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.points.range");
    }
}
