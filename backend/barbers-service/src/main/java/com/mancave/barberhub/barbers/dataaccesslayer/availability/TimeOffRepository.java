package com.mancave.barberhub.barbers.dataaccesslayer.availability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TimeOffRepository extends JpaRepository<TimeOff, UUID> {

    List<TimeOff> findAllByBarberIdAndEndDateGreaterThanEqualOrderByStartDate(UUID barberId, LocalDate date);

    Optional<TimeOff> findByTimeOffIdAndBarberId(UUID timeOffId, UUID barberId);
}
