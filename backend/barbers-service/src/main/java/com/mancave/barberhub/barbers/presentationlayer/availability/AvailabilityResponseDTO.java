package com.mancave.barberhub.barbers.presentationlayer.availability;

import java.util.List;
import java.util.UUID;

public record AvailabilityResponseDTO(
        UUID barberId,
        List<WorkingDayDTO> weeklyHours,
        List<TimeOffResponseDTO> timeOff
) {

    public AvailabilityResponseDTO withoutReasons() {
        return new AvailabilityResponseDTO(barberId, weeklyHours,
                timeOff.stream().map(TimeOffResponseDTO::withoutReason).toList());
    }
}
