
package com.mancave.barberhub.barbers.dataaccesslayer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BarberRepository
        extends JpaRepository<Barber, BarberIdentifier> {

    Optional<Barber> findByContactInfo_EmailIgnoreCase(
            String email
    );

    boolean existsByContactInfo_EmailIgnoreCase(
            String email
    );

    List<Barber> findAllByBarberStatusOrderByFirstNameAscLastNameAsc(
            BarberStatusEnum barberStatus
    );

    List<Barber> findAllByBarberStatusAndServiceIdsContainingOrderByFirstNameAscLastNameAsc(
            BarberStatusEnum barberStatus,
            UUID serviceId
    );
}
