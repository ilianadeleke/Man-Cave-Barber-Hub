package com.mancave.barberhub.catalog.dataaccesslayer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BarberServiceRepository extends JpaRepository<BarberService, UUID> {

    List<BarberService> findAllByActiveTrueOrderByNameAsc();

    List<BarberService> findAllByOrderByNameAsc();
}