package com.mancave.barberhub.catalog.presentationlayer;

import com.mancave.barberhub.catalog.dataaccesslayer.ServiceCategoryEnum;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceRequestModel(
        @NotBlank(message = "{validation.name.required}")
        @Size(max = 80, message = "{validation.name.size}")
        String name,

        @NotBlank(message = "{validation.description.required}")
        @Size(max = 255, message = "{validation.description.size}")
        String description,

        @NotNull(message = "{validation.category.required}")
        ServiceCategoryEnum category,

        @NotNull(message = "{validation.durationMinutes.required}")
        @Positive(message = "{validation.durationMinutes.positive}")
        Integer durationMinutes,

        @NotNull(message = "{validation.price.required}")
        @Positive(message = "{validation.price.positive}")
        @Digits(integer = 6, fraction = 2, message = "{validation.price.digits}")
        BigDecimal price,

        @NotNull(message = "{validation.active.required}")
        Boolean active,

        @Size(max = 20, message = "{validation.badge.size}")
        String badge,

        Boolean priceFrom) {

    /** Request without display options: no badge and a fixed price. */
    public ServiceRequestModel(String name, String description, ServiceCategoryEnum category,
                               Integer durationMinutes, BigDecimal price, Boolean active) {
        this(name, description, category, durationMinutes, price, active, null, null);
    }

    /** Missing priceFrom means a fixed price. */
    public boolean isPriceFrom() {
        return Boolean.TRUE.equals(priceFrom);
    }
}