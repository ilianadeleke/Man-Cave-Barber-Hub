package com.mancave.barberhub.barbers.presentationlayer.availability;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record TimeOffRequestDTO(

        @NotNull(message = "{validation.required}")
        LocalDate startDate,

        @NotNull(message = "{validation.required}")
        LocalDate endDate,

        @NotNull(message = "{validation.required}")
        Boolean fullDay,

        LocalTime startTime,

        LocalTime endTime,

        @Size(max = 255, message = "{validation.tooLong}")
        String reason

) {
}
