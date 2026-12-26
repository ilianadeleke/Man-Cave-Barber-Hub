package com.mancave.barberhub.loyalty.presentationlayer;

import jakarta.validation.constraints.*;

public record RewardRequestModel(
        @NotBlank(message = "{validation.name.required}")
        @Size(max = 80, message = "{validation.name.size}")
        String name,

        @Size(max = 255, message = "{validation.description.size}")
        String description,

        @NotNull(message = "{validation.pointsCost.required}")
        @Min(value = 1, message = "{validation.pointsCost.range}")
        @Max(value = 100000, message = "{validation.pointsCost.range}")
        Integer pointsCost,

        @NotNull(message = "{validation.active.required}")
        Boolean active) {
}
