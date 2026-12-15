package com.mancave.barberhub.barbers.presentationlayer.availability;

import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record WorkingDayDTO(

        @NotNull(message = "{validation.required}")
        @Min(value = 1, message = "{validation.availability.days}")
        @Max(value = 7, message = "{validation.availability.days}")
        Integer dayOfWeek,

        @NotNull(message = "{validation.required}")
        Boolean working,

        LocalTime startTime,

        LocalTime endTime,

        LocalTime breakStart,

        LocalTime breakEnd

) {

    public static WorkingDayDTO from(WorkingDay day) {
        return new WorkingDayDTO(day.getDayOfWeek(), true, day.getStartTime(), day.getEndTime(),
                day.getBreakStart(), day.getBreakEnd());
    }

    public static WorkingDayDTO dayOff(int dayOfWeek) {
        return new WorkingDayDTO(dayOfWeek, false, null, null, null, null);
    }
}
