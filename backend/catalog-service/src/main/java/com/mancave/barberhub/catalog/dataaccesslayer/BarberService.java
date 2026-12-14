package com.mancave.barberhub.catalog.dataaccesslayer;

import com.mancave.barberhub.catalog.utils.exceptions.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Entity
@Table(name = "services")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BarberService {

    static final int MAX_NAME_LENGTH = 80;
    static final int MAX_DESCRIPTION_LENGTH = 255;
    static final int PRICE_INTEGER_DIGITS = 6;
    static final int PRICE_FRACTION_DIGITS = 2;
    static final int MAX_BADGE_LENGTH = 20;

    @Id
    @Column(name = "service_id", nullable = false, updatable = false)
    private UUID serviceId;

    @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "description", nullable = false, length = MAX_DESCRIPTION_LENGTH)
    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category", nullable = false, length = 20)
    private ServiceCategoryEnum category;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "price", nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    /** Short label shown on the service card, for example "Popular". Null when there is none. */
    @Column(name = "badge", length = MAX_BADGE_LENGTH)
    private String badge;

    /** True when the price is a starting price ("from $60"), set at consultation. */
    @Column(name = "price_from", nullable = false)
    private boolean priceFrom;

    public static BarberService create(String name, String description, ServiceCategoryEnum category,
                                       Integer durationMinutes, BigDecimal price, boolean active) {
        BarberService service = new BarberService();
        service.serviceId = UUID.randomUUID();
        service.update(name, description, category, durationMinutes, price, active);
        return service;
    }

    public void update(String name, String description, ServiceCategoryEnum category,
                       Integer durationMinutes, BigDecimal price, boolean active) {
        String checkedName = requireText(name, MAX_NAME_LENGTH, "name");
        String checkedDescription = requireText(description, MAX_DESCRIPTION_LENGTH, "description");
        if (category == null) {
            throw new InvalidInputException("validation.category.required");
        }
        int checkedDuration = requirePositiveDuration(durationMinutes);
        BigDecimal checkedPrice = requireValidPrice(price);

        this.name = checkedName;
        this.description = checkedDescription;
        this.category = category;
        this.durationMinutes = checkedDuration;
        this.price = checkedPrice;
        this.active = active;
    }

    /** Sets how the service is shown to customers. A blank badge removes it. */
    public void updateDisplay(String badge, boolean priceFrom) {
        String checkedBadge = null;
        if (badge != null && !badge.isBlank()) {
            checkedBadge = badge.trim();
            if (checkedBadge.length() > MAX_BADGE_LENGTH) {
                throw new InvalidInputException("validation.badge.size");
            }
        }
        this.badge = checkedBadge;
        this.priceFrom = priceFrom;
    }

    public void deactivate() {
        this.active = false;
    }

    private static String requireText(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("validation." + field + ".required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidInputException("validation." + field + ".size");
        }
        return trimmed;
    }

    private static int requirePositiveDuration(Integer durationMinutes) {
        if (durationMinutes == null) {
            throw new InvalidInputException("validation.durationMinutes.required");
        }
        if (durationMinutes <= 0) {
            throw new InvalidInputException("validation.durationMinutes.positive");
        }
        return durationMinutes;
    }

    private static BigDecimal requireValidPrice(BigDecimal price) {
        if (price == null) {
            throw new InvalidInputException("validation.price.required");
        }
        if (price.signum() <= 0) {
            throw new InvalidInputException("validation.price.positive");
        }
        BigDecimal stripped = price.stripTrailingZeros();
        if (stripped.scale() > PRICE_FRACTION_DIGITS
                || stripped.precision() - stripped.scale() > PRICE_INTEGER_DIGITS) {
            throw new InvalidInputException("validation.price.digits");
        }
        return price.setScale(PRICE_FRACTION_DIGITS, RoundingMode.UNNECESSARY);
    }
}