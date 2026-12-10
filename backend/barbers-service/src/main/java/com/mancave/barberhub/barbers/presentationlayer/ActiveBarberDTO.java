package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import java.util.Set;
import java.util.UUID;

/** Booking projection deliberately excludes contact and commission data. */
public record ActiveBarberDTO(UUID barberId, String firstName, String lastName,
        String bio, String profilePhotoUrl, Set<UUID> serviceIds) {
    public static ActiveBarberDTO from(Barber barber) {
        return new ActiveBarberDTO(barber.getBarberId(), barber.getFirstName(), barber.getLastName(),
                barber.getBio(), barber.getProfilePhotoUrl(), barber.getServiceIds());
    }
}
