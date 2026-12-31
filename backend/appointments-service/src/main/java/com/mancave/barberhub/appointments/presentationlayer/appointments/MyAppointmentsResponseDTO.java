package com.mancave.barberhub.appointments.presentationlayer.appointments;

import java.util.List;

public record MyAppointmentsResponseDTO(
        int cancellationNoticeHours,
        List<CustomerAppointmentDTO> upcoming,
        List<CustomerAppointmentDTO> history
) {
}
