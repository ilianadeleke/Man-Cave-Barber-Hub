package com.mancave.barberhub.appointments.dataaccesslayer.appointments;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    Optional<Appointment> findByAppointmentIdAndCustomerSub(UUID appointmentId, String customerSub);

    List<Appointment> findAllByCustomerSubOrderByAppointmentDateAscStartTimeAsc(String customerSub);

}
