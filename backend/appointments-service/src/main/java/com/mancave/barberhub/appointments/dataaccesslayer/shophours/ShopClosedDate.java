package com.mancave.barberhub.appointments.dataaccesslayer.shophours;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "shop_closed_dates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShopClosedDate {

    @Id
    @Column(name = "closed_date", nullable = false, updatable = false)
    private LocalDate closedDate;

    @Column(length = 255)
    private String reason;

    public ShopClosedDate(LocalDate closedDate, String reason) {
        this.closedDate = closedDate;
        this.reason = reason;
    }
}
