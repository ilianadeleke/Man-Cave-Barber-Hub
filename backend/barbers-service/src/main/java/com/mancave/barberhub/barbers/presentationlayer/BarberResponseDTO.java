
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.dataaccesslayer.BarberStatusEnum;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record BarberResponseDTO(

        UUID barberId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        BigDecimal barberPercentage,
        BigDecimal shopPercentage,
        BarberStatusEnum barberStatus,
        String bio,
        String profilePhotoUrl,
        Set<UUID> serviceIds,
        Boolean invitationRequested

) {

    public BarberResponseDTO withInvitation(boolean requested) {
        return new BarberResponseDTO(barberId, firstName, lastName, email, phoneNumber, barberPercentage,
                shopPercentage, barberStatus, bio, profilePhotoUrl, serviceIds, requested);
    }

    public static BarberResponseDTO from(Barber barber) {

        return new BarberResponseDTO(
                barber.getBarberId(),
                barber.getFirstName(),
                barber.getLastName(),
                barber.getContactInfo().getEmail(),
                barber.getContactInfo().getPhoneNumber(),
                barber.getCommissionRate().getBarberPercentage(),
                barber.getCommissionRate().getShopPercentage(),
                barber.getBarberStatus(),
                barber.getBio(),
                barber.getProfilePhotoUrl(),
                barber.getServiceIds(), null
        );
    }
}
