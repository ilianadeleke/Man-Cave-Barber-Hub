package com.mancave.barberhub.barbers.businesslayer;

import java.util.UUID;

public interface UpcomingAppointmentsLookup {
    int countUpcoming(UUID barberId);
}
