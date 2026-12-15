package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WorkingDayDTO;

import java.util.List;
import java.util.UUID;

public interface AppointmentConflictChecker {

    int countAppointmentsOutsideWeeklyHours(UUID barberId, List<WorkingDayDTO> weeklyHours);

    int countAppointmentsDuringTimeOff(UUID barberId, TimeOffRequestDTO timeOff);
}
