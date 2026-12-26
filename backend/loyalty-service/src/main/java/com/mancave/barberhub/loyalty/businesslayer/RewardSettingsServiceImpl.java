package com.mancave.barberhub.loyalty.businesslayer;

import com.mancave.barberhub.loyalty.dataaccesslayer.EarningRule;
import com.mancave.barberhub.loyalty.dataaccesslayer.EarningRuleRepository;
import com.mancave.barberhub.loyalty.dataaccesslayer.Reward;
import com.mancave.barberhub.loyalty.dataaccesslayer.RewardRepository;
import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleResponseModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardResponseModel;
import com.mancave.barberhub.loyalty.utils.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RewardSettingsServiceImpl implements RewardSettingsService {

    private final EarningRuleRepository earningRuleRepository;
    private final RewardRepository rewardRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public EarningRuleResponseModel getEarningRule() {
        return earningRuleRepository.findById(EarningRule.SINGLETON_ID)
                .map(EarningRuleResponseModel::from)
                .orElseThrow(() -> new NotFoundException("error.earningRule.notFound"));
    }

    @Override
    @Transactional
    public EarningRuleResponseModel saveEarningRule(EarningRuleRequestModel request, String updatedBy) {
        Instant now = Instant.now(clock);
        EarningRule rule = earningRuleRepository.findById(EarningRule.SINGLETON_ID)
                .map(existing -> {
                    existing.change(request.method(), request.points(), now, updatedBy);
                    return existing;
                })
                .orElseGet(() -> EarningRule.create(request.method(), request.points(), now, updatedBy));

        EarningRule saved = earningRuleRepository.save(rule);
        log.info("Earning rule set to {} points per {} by {}", saved.getPoints(), saved.getMethod(), updatedBy);
        return EarningRuleResponseModel.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RewardResponseModel> getAllRewards() {
        return rewardRepository.findAllByOrderByPointsCostAscNameAsc().stream()
                .map(RewardResponseModel::from)
                .toList();
    }

    @Override
    @Transactional
    public RewardResponseModel addReward(RewardRequestModel request) {
        Reward reward = rewardRepository.save(Reward.create(request.name(), request.description(),
                request.pointsCost(), request.active(), Instant.now(clock)));
        log.info("Added reward {}", reward.getRewardId());
        return RewardResponseModel.from(reward);
    }

    @Override
    @Transactional
    public RewardResponseModel updateReward(UUID rewardId, RewardRequestModel request) {
        Reward reward = findReward(rewardId);
        reward.update(request.name(), request.description(), request.pointsCost(), request.active(),
                Instant.now(clock));
        Reward saved = rewardRepository.save(reward);
        log.info("Updated reward {}", rewardId);
        return RewardResponseModel.from(saved);
    }

    @Override
    @Transactional
    public RewardResponseModel changeRewardStatus(UUID rewardId, boolean active) {
        Reward reward = findReward(rewardId);
        reward.changeActive(active, Instant.now(clock));
        Reward saved = rewardRepository.save(reward);
        log.info("Reward {} turned {}", rewardId, active ? "on" : "off");
        return RewardResponseModel.from(saved);
    }

    @Override
    @Transactional
    public void removeReward(UUID rewardId) {
        rewardRepository.delete(findReward(rewardId));
        log.info("Removed reward {}", rewardId);
    }

    private Reward findReward(UUID rewardId) {
        return rewardRepository.findById(rewardId)
                .orElseThrow(() -> new NotFoundException("error.reward.notFound"));
    }
}
