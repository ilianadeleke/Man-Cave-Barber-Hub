package com.mancave.barberhub.appointments.dataaccesslayer.shophours;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Entity
@Table(name = "shop_hours")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShopHours {

    @Id
    @Column(name = "day_of_week", nullable = false, updatable = false)
    private Integer dayOfWeek;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(nullable = false)
    private boolean closed;

    public ShopHours(int dayOfWeek, LocalTime openTime, LocalTime closeTime, boolean closed) {
        this.dayOfWeek = dayOfWeek;
        update(openTime, closeTime, closed);
    }

    public void update(LocalTime openTime, LocalTime closeTime, boolean closed) {
        this.openTime = closed ? null : openTime;
        this.closeTime = closed ? null : closeTime;
        this.closed = closed;
    }
}
