package com.mancave.barberhub.loyalty.businesslayer;

import com.mancave.barberhub.loyalty.dataaccesslayer.EarningMethod;
import com.mancave.barberhub.loyalty.dataaccesslayer.EarningRule;
import com.mancave.barberhub.loyalty.dataaccesslayer.EarningRuleRepository;
import com.mancave.barberhub.loyalty.dataaccesslayer.Reward;
import com.mancave.barberhub.loyalty.dataaccesslayer.RewardRepository;
import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.EarningRuleResponseModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardRequestModel;
import com.mancave.barberhub.loyalty.presentationlayer.RewardResponseModel;
import com.mancave.barberhub.loyalty.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RewardSettingsServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-25T15:00:00Z");

    @Mock
    private EarningRuleRepository earningRuleRepository;

    @Mock
    private RewardRepository rewardRepository;

    private RewardSettingsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RewardSettingsServiceImpl(earningRuleRepository, rewardRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void getEarningRule_returnsTheSavedRule() {
        when(earningRuleRepository.findById(EarningRule.SINGLETON_ID))
                .thenReturn(Optional.of(EarningRule.create(EarningMethod.VISIT, 10, NOW, null)));

        EarningRuleResponseModel rule = service.getEarningRule();

        assertThat(rule.method()).isEqualTo(EarningMethod.VISIT);
        assertThat(rule.points()).isEqualTo(10);
    }

    @Test
    void getEarningRule_whenTheRowIsMissing_isNotFound() {
        when(earningRuleRepository.findById(EarningRule.SINGLETON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getEarningRule())
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.earningRule.notFound");
    }

    @Test
    void saveEarningRule_changesTheExistingRuleAndRecordsWhoChangedIt() {
        EarningRule existing = EarningRule.create(EarningMethod.VISIT, 10, NOW.minusSeconds(3600), null);
        when(earningRuleRepository.findById(EarningRule.SINGLETON_ID)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.save(any(EarningRule.class))).thenAnswer(call -> call.getArgument(0));

        EarningRuleResponseModel saved = service.saveEarningRule(
                new EarningRuleRequestModel(EarningMethod.DOLLAR, 2), "auth0|admin");

        assertThat(saved.method()).isEqualTo(EarningMethod.DOLLAR);
        assertThat(saved.points()).isEqualTo(2);
        assertThat(saved.updatedAt()).isEqualTo(NOW);
        assertThat(existing.getUpdatedBy()).isEqualTo("auth0|admin");
    }

    @Test
    void saveEarningRule_whenTheRowIsMissing_createsIt() {
        when(earningRuleRepository.findById(EarningRule.SINGLETON_ID)).thenReturn(Optional.empty());
        when(earningRuleRepository.save(any(EarningRule.class))).thenAnswer(call -> call.getArgument(0));

        EarningRuleResponseModel saved = service.saveEarningRule(
                new EarningRuleRequestModel(EarningMethod.VISIT, 25), null);

        assertThat(saved.points()).isEqualTo(25);
    }

    @Test
    void getAllRewards_includesTurnedOffRewards() {
        when(rewardRepository.findAllByOrderByPointsCostAscNameAsc()).thenReturn(List.of(
                Reward.create("Free shave", null, 150, false, NOW),
                Reward.create("Free haircut", null, 300, true, NOW)));

        assertThat(service.getAllRewards())
                .extracting(RewardResponseModel::name, RewardResponseModel::active)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Free shave", false),
                        org.assertj.core.groups.Tuple.tuple("Free haircut", true));
    }

    @Test
    void addReward_savesANewReward() {
        when(rewardRepository.save(any(Reward.class))).thenAnswer(call -> call.getArgument(0));

        RewardResponseModel added = service.addReward(new RewardRequestModel("Free shave", "Hot towel", 150, true));

        assertThat(added.rewardId()).isNotNull();
        assertThat(added.name()).isEqualTo("Free shave");
        assertThat(added.description()).isEqualTo("Hot towel");
        assertThat(added.pointsCost()).isEqualTo(150);
        assertThat(added.active()).isTrue();
    }

    @Test
    void updateReward_changesTheReward() {
        Reward reward = Reward.create("Free shave", null, 150, true, NOW);
        when(rewardRepository.findById(reward.getRewardId())).thenReturn(Optional.of(reward));
        when(rewardRepository.save(reward)).thenReturn(reward);

        RewardResponseModel updated = service.updateReward(reward.getRewardId(),
                new RewardRequestModel("Free shave and trim", null, 200, false));

        assertThat(updated.name()).isEqualTo("Free shave and trim");
        assertThat(updated.pointsCost()).isEqualTo(200);
        assertThat(updated.active()).isFalse();
    }

    @Test
    void changeRewardStatus_turnsTheRewardOff() {
        Reward reward = Reward.create("Free shave", null, 150, true, NOW);
        when(rewardRepository.findById(reward.getRewardId())).thenReturn(Optional.of(reward));
        when(rewardRepository.save(reward)).thenReturn(reward);

        RewardResponseModel changed = service.changeRewardStatus(reward.getRewardId(), false);

        assertThat(changed.active()).isFalse();
        assertThat(changed.name()).isEqualTo("Free shave");
    }

    @Test
    void removeReward_deletesTheReward() {
        Reward reward = Reward.create("Free shave", null, 150, true, NOW);
        when(rewardRepository.findById(reward.getRewardId())).thenReturn(Optional.of(reward));

        service.removeReward(reward.getRewardId());

        verify(rewardRepository).delete(reward);
    }

    @Test
    void unknownReward_isNotFound() {
        UUID unknown = UUID.randomUUID();
        when(rewardRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeReward(unknown))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.reward.notFound");
        verify(rewardRepository, never()).delete(any());
    }
}
