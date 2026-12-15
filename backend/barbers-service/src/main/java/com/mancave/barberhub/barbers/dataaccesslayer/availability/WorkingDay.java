package com.mancave.barberhub.barbers.dataaccesslayer.availability;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "barber_working_days")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkingDay {

    @Id
    @Column(name = "working_day_id", nullable = false)
    private UUID workingDayId;

    @Column(name = "barber_id", nullable = false)
    private UUID barberId;

    @Column(name = "day_of_week", nullable = false)
    private int dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "break_start")
    private LocalTime breakStart;

    @Column(name = "break_end")
    private LocalTime breakEnd;

    public WorkingDay(
            UUID barberId,
            int dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime breakStart,
            LocalTime breakEnd
    ) {
        this.workingDayId = UUID.randomUUID();
        this.barberId = Objects.requireNonNull(barberId);
        this.dayOfWeek = dayOfWeek;
        this.startTime = Objects.requireNonNull(startTime);
        this.endTime = Objects.requireNonNull(endTime);
        this.breakStart = breakStart;
        this.breakEnd = breakEnd;
    }
}
