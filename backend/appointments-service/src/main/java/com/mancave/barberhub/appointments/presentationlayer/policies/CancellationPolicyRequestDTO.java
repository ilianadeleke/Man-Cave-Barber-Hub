package com.mancave.barberhub.appointments.presentationlayer.policies;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CancellationPolicyRequestDTO(
        @NotNull(message = "error.policies.noticeRequired")
        @Min(value = 0, message = "error.policies.noticeRange")
        @Max(value = 168, message = "error.policies.noticeRange")
        Integer noticeHours
) {
}
