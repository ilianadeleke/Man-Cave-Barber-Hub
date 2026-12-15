package com.mancave.barberhub.barbers.dataaccesslayer.availability;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "barber_time_off")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TimeOff {

    @Id
    @Column(name = "time_off_id", nullable = false)
    private UUID timeOffId;

    @Column(name = "barber_id", nullable = false)
    private UUID barberId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "reason", length = 255)
    private String reason;

    public TimeOff(
            UUID barberId,
            LocalDate startDate,
            LocalDate endDate,
            LocalTime startTime,
            LocalTime endTime,
            String reason
    ) {
        this.timeOffId = UUID.randomUUID();
        this.barberId = Objects.requireNonNull(barberId);
        this.startDate = Objects.requireNonNull(startDate);
        this.endDate = Objects.requireNonNull(endDate);
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = reason;
    }

    public boolean isFullDay() {
        return startTime == null;
    }
}
