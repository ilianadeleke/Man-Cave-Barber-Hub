package com.mancave.barberhub.loyalty.presentationlayer;


import com.mancave.barberhub.loyalty.dataaccesslayer.Reward;

import java.util.UUID;

public record RewardResponseModel(UUID rewardId, String name, String description, int pointsCost, boolean active) {

    public static RewardResponseModel from(Reward reward) {
        return new RewardResponseModel(reward.getRewardId(), reward.getName(), reward.getDescription(),
                reward.getPointsCost(), reward.isActive());
    }
}
