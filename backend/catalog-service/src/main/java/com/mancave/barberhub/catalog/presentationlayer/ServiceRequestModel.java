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
        Boolean active) {
}