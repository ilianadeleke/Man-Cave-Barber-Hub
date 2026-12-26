package com.mancave.barberhub.loyalty.dataaccesslayer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migration on H2, so it also checks that the tables match the entities. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RewardSettingsRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-25T15:00:00Z");

    @Autowired
    private EarningRuleRepository earningRuleRepository;

    @Autowired
    private RewardRepository rewardRepository;

    @BeforeEach
    void setUp() {
        rewardRepository.deleteAll();
    }

    @Test
    void migration_createsTheDefaultRuleOfTenPointsPerVisit() {
        EarningRule rule = earningRuleRepository.findById(EarningRule.SINGLETON_ID).orElseThrow();

        assertThat(rule.getMethod()).isEqualTo(EarningMethod.VISIT);
        assertThat(rule.getPoints()).isEqualTo(10);
    }

    @Test
    void findAllByOrderByPointsCostAscNameAsc_returnsCheapestFirstThenByName() {
        rewardRepository.saveAndFlush(Reward.create("Free haircut", null, 300, true, NOW));
        rewardRepository.saveAndFlush(Reward.create("Free shave", null, 150, false, NOW));
        rewardRepository.saveAndFlush(Reward.create("Beard trim", "Quick trim", 150, true, NOW));

        assertThat(rewardRepository.findAllByOrderByPointsCostAscNameAsc())
                .extracting(Reward::getName)
                .containsExactly("Beard trim", "Free shave", "Free haircut");
    }
}
