package com.mancave.barberhub.appointments.dataaccesslayer.shophours;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ShopClosedDateRepository extends JpaRepository<ShopClosedDate, LocalDate> {
    List<ShopClosedDate> findAllByClosedDateGreaterThanEqualOrderByClosedDateAsc(LocalDate date);
}
