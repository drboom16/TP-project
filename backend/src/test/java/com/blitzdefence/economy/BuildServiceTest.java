package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BuildServiceTest {

    private final GameConfig config = GameConfig.defaults();
    private final BuildService buildService = new BuildService(config);

    @Test
    void repairCostIsTenThousandOfEachPerHp() {
        assertThat(buildService.repairCost(3))
                .isEqualTo(new Cost(30_000, 30_000, 30_000, 30_000));
        assertThat(buildService.repairCost(0)).isEqualTo(Cost.ZERO);
    }

    @Test
    void sellRefundIsHalfOfTotalSpent() {
        assertThat(buildService.sellRefund(Cost.steel(750))).isEqualTo(Cost.steel(375));
        assertThat(buildService.sellRefund(Cost.gold(100))).isEqualTo(Cost.gold(50));
    }

    @Test
    void upgradeCostIsAFractionOfTotalSpent() {
        GameConfig.UpgradeSpec crewTraining = config.upgrades().crewTraining();
        assertThat(buildService.upgradeCost(crewTraining, 750, 0)).isEqualTo(300L);

        GameConfig.UpgradeSpec plant = config.upgrades().plantEfficiency();
        assertThat(buildService.upgradeCost(plant, 100, 0)).isEqualTo(30L);
    }

    @Test
    void upgradeCostRejectsMaxLevel() {
        GameConfig.UpgradeSpec munitions = config.upgrades().improvedMunitions();
        assertThatThrownBy(() -> buildService.upgradeCost(munitions, 750, munitions.maxLevels()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
