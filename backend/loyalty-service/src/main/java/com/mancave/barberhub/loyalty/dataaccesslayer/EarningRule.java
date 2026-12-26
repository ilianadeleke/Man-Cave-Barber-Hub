package com.mancave.barberhub.loyalty.dataaccesslayer;

import com.mancave.barberhub.loyalty.utils.exceptions.InvalidInputException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Entity
@Table(name = "earning_rule")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EarningRule {

    public static final int SINGLETON_ID = 1;
    public static final int MIN_POINTS = 1;
    public static final int MAX_POINTS = 1000;
    private static final BigDecimal MAX_EARNED_PER_VISIT = BigDecimal.valueOf(Integer.MAX_VALUE);

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Integer id = SINGLETON_ID;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "method", nullable = false, length = 10)
    private EarningMethod method;

    @Column(name = "points", nullable = false)
    private int points;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by")
    private String updatedBy;

    public static EarningRule create(EarningMethod method, Integer points, Instant now, String updatedBy) {
        EarningRule rule = new EarningRule();
        rule.change(method, points, now, updatedBy);
        return rule;
    }

    public void change(EarningMethod method, Integer points, Instant now, String updatedBy) {
        if (method == null) {
            throw new InvalidInputException("validation.method.required");
        }
        if (points == null) {
            throw new InvalidInputException("validation.points.required");
        }
        if (points < MIN_POINTS || points > MAX_POINTS) {
            throw new InvalidInputException("validation.points.range");
        }
        this.method = method;
        this.points = points;
        this.updatedAt = now;
        this.updatedBy = updatedBy;
    }

    /** Points for one completed visit. Per dollar, only whole dollars count: $34.99 at 2 points per dollar is 68. */
    public int pointsFor(BigDecimal amountSpent) {
        if (method == EarningMethod.VISIT) {
            return points;
        }
        if (amountSpent == null || amountSpent.signum() <= 0) {
            return 0;
        }
        BigDecimal earned = amountSpent.setScale(0, RoundingMode.FLOOR).multiply(BigDecimal.valueOf(points));
        return earned.min(MAX_EARNED_PER_VISIT).intValueExact();    }
}
