package com.mancave.barberhub.appointments.dataaccesslayer.appointments;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    Optional<Appointment> findByAppointmentIdAndCustomerSub(UUID appointmentId, String customerSub);

    List<Appointment> findAllByCustomerSubOrderByAppointmentDateAscStartTimeAsc(String customerSub);

    // One UPDATE: the database only changes a row that is still BOOKED, so a second request gets 0.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Appointment a
               SET a.status = com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus.CANCELLED,
                   a.cancelledAt = :now
             WHERE a.appointmentId = :id
               AND a.customerSub = :sub
               AND a.status = com.mancave.barberhub.appointments.dataaccesslayer.appointments.AppointmentStatus.BOOKED
            """)
    int cancelIfBooked(@Param("id") UUID appointmentId, @Param("sub") String customerSub, @Param("now") Instant now);
}

