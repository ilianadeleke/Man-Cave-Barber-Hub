package com.mancave.barberhub.appointments.businesslayer.slots;

import java.time.LocalTime;

// A time span inside one day; end is exclusive.
public record TimeRange(LocalTime start, LocalTime end) {

    boolean overlaps(int startMinute, int endMinute) {
        return startMinute < minuteOf(end) && minuteOf(start) < endMinute;
    }

    static int minuteOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }
}
