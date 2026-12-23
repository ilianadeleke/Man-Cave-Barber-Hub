package com.mancave.barberhub.appointments.presentationlayer.slots;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Slots are sorted by start time, then by barber name.
public record SlotsResponseDTO(
        LocalDate date,
        UUID serviceId,
        String serviceName,
        int durationMinutes,
        BigDecimal price,
        List<SlotDTO> slots
) {
}
