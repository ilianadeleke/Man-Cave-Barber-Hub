package com.mancave.barberhub.appointments.businesslayer.slots;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Times a barber is already booked (or held) on a date. CUST-04a replaces NoBookedSlotsProvider.
public interface BookedSlotsProvider {

    List<TimeRange> bookedTimes(UUID barberId, LocalDate date);
}
