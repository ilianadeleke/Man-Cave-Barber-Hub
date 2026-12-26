package com.mancave.barberhub.loyalty.businesslayer;

import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleResponseModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardResponseModel;

import java.util.List;
import java.util.UUID;

public interface RewardSettingsService {

    EarningRuleResponseModel getEarningRule();

    EarningRuleResponseModel saveEarningRule(EarningRuleRequestModel request, String updatedBy);

    List<RewardResponseModel> getAllRewards();

    RewardResponseModel addReward(RewardRequestModel request);

    RewardResponseModel updateReward(UUID rewardId, RewardRequestModel request);

    RewardResponseModel changeRewardStatus(UUID rewardId, boolean active);

    void removeReward(UUID rewardId);
}
