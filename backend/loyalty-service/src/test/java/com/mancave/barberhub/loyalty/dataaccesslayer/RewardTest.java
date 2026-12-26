package com.mancave.barberhub.loyalty.dataaccesslayer;

import com.mancave.barberhub.loyalty.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RewardTest {

    private static final Instant NOW = Instant.parse("2026-12-25T15:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    @Test
    void create_trimsTheTextAndKeepsTheCost() {
        Reward reward = Reward.create("  Free beard trim ", "  On your next visit ", 100, true, NOW);

        assertThat(reward.getRewardId()).isNotNull();
        assertThat(reward.getName()).isEqualTo("Free beard trim");
        assertThat(reward.getDescription()).isEqualTo("On your next visit");
        assertThat(reward.getPointsCost()).isEqualTo(100);
        assertThat(reward.isActive()).isTrue();
        assertThat(reward.getCreatedAt()).isEqualTo(NOW);
        assertThat(reward.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void create_withBlankDescription_savesNoDescription() {
        Reward reward = Reward.create("Free shave", "   ", 150, false, NOW);

        assertThat(reward.getDescription()).isNull();
        assertThat(reward.isActive()).isFalse();
    }

    @Test
    void update_changesEverythingButTheCreationDate() {
        Reward reward = Reward.create("Free shave", null, 150, true, NOW);

        reward.update("$10 off", "Any service", 200, false, LATER);

        assertThat(reward.getName()).isEqualTo("$10 off");
        assertThat(reward.getDescription()).isEqualTo("Any service");
        assertThat(reward.getPointsCost()).isEqualTo(200);
        assertThat(reward.isActive()).isFalse();
        assertThat(reward.getCreatedAt()).isEqualTo(NOW);
        assertThat(reward.getUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void changeActive_turnsTheRewardOffAndOnWithoutChangingIt() {
        Reward reward = Reward.create("Free shave", null, 150, true, NOW);

        reward.changeActive(false, LATER);
        assertThat(reward.isActive()).isFalse();
        assertThat(reward.getUpdatedAt()).isEqualTo(LATER);

        reward.changeActive(true, LATER);
        assertThat(reward.isActive()).isTrue();
        assertThat(reward.getPointsCost()).isEqualTo(150);
    }

    @Test
    void create_withBlankName_isRefused() {
        assertThatThrownBy(() -> Reward.create(" ", null, 100, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.name.required");
        assertThatThrownBy(() -> Reward.create(null, null, 100, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.name.required");
    }

    @Test
    void create_withTooLongText_isRefused() {
        assertThatThrownBy(() -> Reward.create("a".repeat(81), null, 100, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.name.size");
        assertThatThrownBy(() -> Reward.create("Free shave", "a".repeat(256), 100, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.description.size");
    }

    @Test
    void create_withInvalidCost_isRefused() {
        assertThatThrownBy(() -> Reward.create("Free shave", null, null, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.pointsCost.required");
        assertThatThrownBy(() -> Reward.create("Free shave", null, 0, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.pointsCost.range");
        assertThatThrownBy(() -> Reward.create("Free shave", null, 100_001, true, NOW))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("validation.pointsCost.range");
    }
}
