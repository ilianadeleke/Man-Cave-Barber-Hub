package com.mancave.barberhub.appointments.businesslayer.slots;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// No bookings exist before CUST-04a, so nothing is taken yet.
@Component
public class NoBookedSlotsProvider implements BookedSlotsProvider {

    @Override
    public List<TimeRange> bookedTimes(UUID barberId, LocalDate date) {
        return List.of();
    }
}
