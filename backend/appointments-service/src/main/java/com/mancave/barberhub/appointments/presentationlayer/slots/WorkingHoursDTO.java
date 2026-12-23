package com.mancave.barberhub.appointments.presentationlayer.slots;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;
import java.util.UUID;

// When a barber works on a day, inside the shop's hours. The page uses it to show booked times as taken.
public record WorkingHoursDTO(
        UUID barberId,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime
) {
}
