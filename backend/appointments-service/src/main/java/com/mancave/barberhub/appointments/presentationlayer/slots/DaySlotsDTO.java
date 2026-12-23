package com.mancave.barberhub.appointments.presentationlayer.slots;

import java.time.LocalDate;
import java.util.List;

// workingHours is empty when the shop is closed, the date is past or nobody works that day.
public record DaySlotsDTO(
        LocalDate date,
        List<WorkingHoursDTO> workingHours,
        List<SlotDTO> slots
) {
}
