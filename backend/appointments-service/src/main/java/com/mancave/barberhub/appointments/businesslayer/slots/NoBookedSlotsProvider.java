package com.mancave.barberhub.appointments.businesslayer.slots;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Booked times stay free until CUST-04b (MCBH-73) blocks them.
@Component
public class NoBookedSlotsProvider implements BookedSlotsProvider {

    @Override
    public List<TimeRange> bookedTimes(UUID barberId, LocalDate date) {
        return List.of();
    }
}
