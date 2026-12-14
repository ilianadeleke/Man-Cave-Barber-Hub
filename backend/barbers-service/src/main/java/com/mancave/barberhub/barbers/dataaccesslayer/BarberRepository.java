
package com.mancave.barberhub.barbers.dataaccesslayer;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BarberRepository
        extends JpaRepository<Barber, BarberIdentifier> {

    Optional<Barber> findByContactInfo_EmailIgnoreCase(
            String email
    );

    boolean existsByContactInfo_EmailIgnoreCase(
            String email
    );

    List<Barber> findAllByBarberStatus(
            BarberStatusEnum barberStatus
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Barber> findByBarberIdentifier(BarberIdentifier identifier);
}
