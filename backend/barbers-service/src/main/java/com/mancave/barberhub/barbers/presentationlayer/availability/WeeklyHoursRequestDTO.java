package com.mancave.barberhub.barbers.presentationlayer.availability;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WeeklyHoursRequestDTO(

        @NotNull(message = "{validation.required}")
        @Size(min = 7, max = 7, message = "{validation.availability.days}")
        List<@NotNull(message = "{validation.required}") @Valid WorkingDayDTO> days

) {
}
