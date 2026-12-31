package com.mancave.barberhub.barbers.businesslayer.availability;

import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

// A new barber starts with the shop's usual week, so customers can book them right away.
// The barber changes it on My availability. Same hours as the shop_hours seed (appointments-service V1).
public final class DefaultWorkingWeek {

    static final LocalTime OPEN = LocalTime.of(9, 0);
    static final LocalTime WEEKDAY_CLOSE = LocalTime.of(19, 0);
    static final LocalTime SATURDAY_CLOSE = LocalTime.of(17, 0);
    static final int SATURDAY = 6;

    private DefaultWorkingWeek() {
    }

    // Monday (1) to Saturday (6). Sunday stays off, like the shop.
    public static List<WorkingDay> forBarber(UUID barberId) {
        return IntStream.rangeClosed(1, SATURDAY)
                .mapToObj(day -> new WorkingDay(
                        barberId,
                        day,
                        OPEN,
                        day == SATURDAY ? SATURDAY_CLOSE : WEEKDAY_CLOSE,
                        null,
                        null))
                .toList();
    }
}
