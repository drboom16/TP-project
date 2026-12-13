package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MIXED — {@code repairCost} is implemented so its test runs. The others are disabled until
 * you implement the corresponding methods; delete the {@code @Disabled} once you do.
 */
class BuildServiceTest {

    private final BuildService buildService = new BuildService(GameConfig.defaults());

    @Test
    void repairCostIsTenThousandOfEachPerHp() {
        // DONE example — this one passes today.
        assertThat(buildService.repairCost(3))
                .isEqualTo(new Cost(30_000, 30_000, 30_000, 30_000));
        assertThat(buildService.repairCost(0)).isEqualTo(Cost.ZERO);
    }

    @Test
    @Disabled("TODO(trainee): implement BuildService.sellRefund")
    void sellRefundIsHalfOfTotalSpent() {
        // A standard gun costs 750 steel; scrapping returns 50% => 375 steel.
        assertThat(buildService.sellRefund(Cost.steel(750))).isEqualTo(Cost.steel(375));
    }

    @Test
    @Disabled("TODO(trainee): implement BuildService.upgradeCost")
    void upgradeCostIsAFractionOfTotalSpent() {
        GameConfig.UpgradeSpec crewTraining = GameConfig.defaults().upgrades().crewTraining();
        // 40% of 750 steel spent so far => 300.
        assertThat(buildService.upgradeCost(crewTraining, 750, 0)).isEqualTo(300L);
    }
}
