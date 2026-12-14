package com.mancave.barberhub.appointments.dataaccesslayer.shophours;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShopHoursRepository extends JpaRepository<ShopHours, Integer> {
    List<ShopHours> findAllByOrderByDayOfWeekAsc();
}
