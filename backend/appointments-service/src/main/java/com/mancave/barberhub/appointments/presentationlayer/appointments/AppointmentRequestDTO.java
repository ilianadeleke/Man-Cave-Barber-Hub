package com.mancave.barberhub.appointments.presentationlayer.appointments;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

// No customer here: the customer always comes from the token.
public record AppointmentRequestDTO(
        @NotNull(message = "error.appointments.serviceRequired") UUID serviceId,
        @NotNull(message = "error.appointments.barberRequired") UUID barberId,
        @NotNull(message = "error.appointments.dateRequired") LocalDate date,
        @NotNull(message = "error.appointments.timeRequired") LocalTime startTime
) {
}
