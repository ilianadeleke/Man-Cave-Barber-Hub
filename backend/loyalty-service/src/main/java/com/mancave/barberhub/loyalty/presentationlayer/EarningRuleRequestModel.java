package com.mancave.barberhub.loyalty.presentationlayer;

import com.mancave.barberhub.loyalty.dataaccesslayer.EarningMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EarningRuleRequestModel(
        @NotNull(message = "{validation.method.required}")
        EarningMethod method,

        @NotNull(message = "{validation.points.required}")
        @Min(value = 1, message = "{validation.points.range}")
        @Max(value = 1000, message = "{validation.points.range}")
        Integer points) {
}
