package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultWorkingWeekTest {

    private final UUID barberId = UUID.randomUUID();

    @Test
    void mondayToSaturdayLikeTheShop_sundayOff() {
        List<WorkingDay> week = DefaultWorkingWeek.forBarber(barberId);

        assertThat(week).extracting(WorkingDay::getDayOfWeek).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(week).allSatisfy(day -> {
            assertThat(day.getBarberId()).isEqualTo(barberId);
            assertThat(day.getStartTime()).isEqualTo(LocalTime.of(9, 0));
            assertThat(day.getBreakStart()).isNull();
            assertThat(day.getBreakEnd()).isNull();
        });
    }

    @Test
    void weekdaysCloseAtSeven_saturdayAtFive() {
        List<WorkingDay> week = DefaultWorkingWeek.forBarber(barberId);

        assertThat(week.subList(0, 5)).allSatisfy(day -> assertThat(day.getEndTime()).isEqualTo(LocalTime.of(19, 0)));
        assertThat(week.get(5).getEndTime()).isEqualTo(LocalTime.of(17, 0));
    }
}
