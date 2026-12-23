package com.mancave.barberhub.appointments.presentationlayer.appointments;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.Appointment;
import com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentResponseDTO(
        UUID appointmentId,
        UUID serviceId,
        String serviceName,
        UUID barberId,
        String barberName,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        int durationMinutes,
        BigDecimal price,
        AppointmentStatus status
) {
    public static AppointmentResponseDTO from(Appointment appointment) {
        return new AppointmentResponseDTO(appointment.getAppointmentId(), appointment.getServiceId(),
                appointment.getServiceName(), appointment.getBarberId(), appointment.getBarberName(),
                appointment.getAppointmentDate(), appointment.getStartTime(), appointment.getEndTime(),
                appointment.getDurationMinutes(), appointment.getPrice(), appointment.getStatus());
    }
}
