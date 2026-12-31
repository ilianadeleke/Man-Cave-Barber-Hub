package com.mancave.barberhub.appointments.dataaccesslayer.policies;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "shop_policies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShopPolicy {

    public static final int SINGLETON_ID = 1;
    public static final int DEFAULT_NOTICE_HOURS = 24;
    public static final int MAX_NOTICE_HOURS = 168;

    @Id
    private Integer id;

    @Column(name = "cancellation_notice_hours", nullable = false)
    private int cancellationNoticeHours;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static ShopPolicy defaults(Instant now) {
        ShopPolicy policy = new ShopPolicy();
        policy.id = SINGLETON_ID;
        policy.cancellationNoticeHours = DEFAULT_NOTICE_HOURS;
        policy.updatedAt = now;
        return policy;
    }

    public void changeCancellationNotice(int hours, Instant now) {
        if (hours < 0 || hours > MAX_NOTICE_HOURS) {
            throw new IllegalArgumentException("The notice must be between 0 and " + MAX_NOTICE_HOURS + " hours.");
        }
        cancellationNoticeHours = hours;
        updatedAt = now;
    }
}
