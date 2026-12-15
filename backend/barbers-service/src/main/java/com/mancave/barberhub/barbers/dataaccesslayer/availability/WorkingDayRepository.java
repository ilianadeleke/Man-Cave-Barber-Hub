package com.mancave.barberhub.barbers.dataaccesslayer.availability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkingDayRepository extends JpaRepository<WorkingDay, UUID> {

    List<WorkingDay> findAllByBarberId(UUID barberId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from WorkingDay w where w.barberId = :barberId")
    void deleteAllForBarber(@Param("barberId") UUID barberId);
}
