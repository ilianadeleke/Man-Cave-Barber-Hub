package com.mancave.barberhub.appointments.dataaccesslayer.appointments;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;


import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "appointments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {

    @Id
    @Column(name = "appointment_id", nullable = false, updatable = false)
    private UUID appointmentId;

    // Auth0 subject of the customer, the same ID the gateway passes as X-User-Sub.
    @Column(name = "customer_sub", nullable = false, updatable = false)
    private String customerSub;

    @Column(name = "barber_id", nullable = false, updatable = false)
    private UUID barberId;

    @Column(name = "barber_name", nullable = false, updatable = false)
    private String barberName;

    @Column(name = "service_id", nullable = false, updatable = false)
    private UUID serviceId;

    @Column(name = "service_name", nullable = false, updatable = false)
    private String serviceName;

    // The price when booked (SHOP-01): a later price change doesn't touch it.
    @Column(nullable = false, updatable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "duration_minutes", nullable = false, updatable = false)
    private int durationMinutes;

    @Column(name = "appointment_date", nullable = false, updatable = false)
    private LocalDate appointmentDate;

    @Column(name = "start_time", nullable = false, updatable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false, updatable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    public static Appointment book(String customerSub, UUID barberId, String barberName, UUID serviceId,
                                   String serviceName, BigDecimal price, int durationMinutes,
                                   LocalDate date, LocalTime startTime, LocalTime endTime, Instant now) {
        Appointment appointment = new Appointment();
        appointment.appointmentId = UUID.randomUUID();
        appointment.customerSub = customerSub;
        appointment.barberId = barberId;
        appointment.barberName = barberName;
        appointment.serviceId = serviceId;
        appointment.serviceName = serviceName;
        appointment.price = price;
        appointment.durationMinutes = durationMinutes;
        appointment.appointmentDate = date;
        appointment.startTime = startTime;
        appointment.endTime = endTime;
        appointment.status = AppointmentStatus.BOOKED;
        appointment.createdAt = now;
        return appointment;
    }

    public LocalDateTime startsAt() {
        return LocalDateTime.of(appointmentDate, startTime);
    }

    public boolean isCancelled() {
        return status == AppointmentStatus.CANCELLED;
    }

    public void cancel(Instant now) {
        status = AppointmentStatus.CANCELLED;
        cancelledAt = now;
    }
}
