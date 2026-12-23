package com.mancave.barberhub.appointments.presentationlayer.slots;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WeekSlotsResponseDTO(
        UUID serviceId,
        String serviceName,
        int durationMinutes,
        BigDecimal price,
        int stepMinutes,
        List<DaySlotsDTO> days
) {
}
