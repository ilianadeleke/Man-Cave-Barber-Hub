package com.mancave.barberhub.appointments.businesslayer.slots;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Times a barber is already booked (or held) on a date. CUST-04b (MCBH-73) replaces NoBookedSlotsProvider.
// Count only BOOKED appointments: a CANCELLED one (CUST-06) gives its time back to other customers.
public interface BookedSlotsProvider {

    List<TimeRange> bookedTimes(UUID barberId, LocalDate date);
}
