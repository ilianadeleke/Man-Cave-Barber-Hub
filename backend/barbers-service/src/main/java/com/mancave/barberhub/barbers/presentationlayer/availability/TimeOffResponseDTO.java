package com.mancave.barberhub.barbers.presentationlayer.availability;

import com.mancave.barberhub.barbers.dataaccesslayer.availability.TimeOff;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record TimeOffResponseDTO(
        UUID timeOffId,
        LocalDate startDate,
        LocalDate endDate,
        boolean fullDay,
        LocalTime startTime,
        LocalTime endTime,
        String reason
) {

    public static TimeOffResponseDTO from(TimeOff timeOff) {
        return new TimeOffResponseDTO(timeOff.getTimeOffId(), timeOff.getStartDate(), timeOff.getEndDate(),
                timeOff.isFullDay(), timeOff.getStartTime(), timeOff.getEndTime(), timeOff.getReason());
    }

    public TimeOffResponseDTO withoutReason() {
        return new TimeOffResponseDTO(timeOffId, startDate, endDate, fullDay, startTime, endTime, null);
    }
}
