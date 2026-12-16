package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.presentationlayer.availability.AvailabilityResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.ConflictCheckResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffResponseDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WeeklyHoursRequestDTO;

import java.util.UUID;

public interface AvailabilityService {

    UUID findBarberIdByAuth0UserId(String auth0UserId);

    AvailabilityResponseDTO getAvailability(UUID barberId);

    AvailabilityResponseDTO updateWeeklyHours(UUID barberId, WeeklyHoursRequestDTO request);

    ConflictCheckResponseDTO checkWeeklyHours(UUID barberId, WeeklyHoursRequestDTO request);

    TimeOffResponseDTO addTimeOff(UUID barberId, TimeOffRequestDTO request);

    ConflictCheckResponseDTO checkTimeOff(UUID barberId, TimeOffRequestDTO request);

    void removeTimeOff(UUID barberId, UUID timeOffId);
}
