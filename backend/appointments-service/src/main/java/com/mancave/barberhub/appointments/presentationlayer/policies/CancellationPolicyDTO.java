package com.mancave.barberhub.appointments.presentationlayer.policies;

import com.mancave.barberhub.appointments.dataaccesslayer.policies.ShopPolicy;

import java.time.Instant;

public record CancellationPolicyDTO(int noticeHours, Instant updatedAt) {

    public static CancellationPolicyDTO from(ShopPolicy policy) {
        return new CancellationPolicyDTO(policy.getCancellationNoticeHours(), policy.getUpdatedAt());
    }
}
