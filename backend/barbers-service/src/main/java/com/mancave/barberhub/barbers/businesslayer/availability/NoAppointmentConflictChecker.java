package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.presentationlayer.availability.TimeOffRequestDTO;
import com.mancave.barberhub.barbers.presentationlayer.availability.WorkingDayDTO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class NoAppointmentConflictChecker implements AppointmentConflictChecker {

    @Override
    public int countAppointmentsOutsideWeeklyHours(UUID barberId, List<WorkingDayDTO> weeklyHours) {
        return 0;
    }

    @Override
    public int countAppointmentsDuringTimeOff(UUID barberId, TimeOffRequestDTO timeOff) {
        return 0;
    }
}
