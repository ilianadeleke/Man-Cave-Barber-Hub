package com.mancave.barberhub.loyalty.presentationlayer;



import jakarta.validation.constraints.NotNull;

public record RewardStatusRequestModel(
        @NotNull(message = "{validation.active.required}")
        Boolean active) {
}
