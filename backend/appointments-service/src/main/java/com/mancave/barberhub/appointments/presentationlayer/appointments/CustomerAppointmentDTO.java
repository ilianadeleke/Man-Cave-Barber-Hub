package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public record CustomerAppointmentDTO(
        UUID appointmentId,
        String serviceName,
        UUID barberId,
        String barberName,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        int durationMinutes,
        BigDecimal price,
        AppointmentStatus status,
        boolean cancellable,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime cancelDeadline
) {
}
