package com.mancave.barberhub.barbers.businesslayer;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class NoUpcomingAppointmentsLookup implements UpcomingAppointmentsLookup {
    @Override
    public int countUpcoming(UUID barberId) {
        return 0;
    }
}
