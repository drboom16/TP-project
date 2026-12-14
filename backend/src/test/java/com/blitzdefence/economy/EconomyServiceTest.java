package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TODO(trainee 1 — economy) — skeleton for the economy tests. Implement {@link EconomyService},
 * then remove the {@code @Disabled} annotations and flesh these out. The scenarios below are
 * the ones the spec cares about; add more.
 */
class EconomyServiceTest {

    private final GameConfig config = GameConfig.defaults();
    private final EconomyService economy = new EconomyService(config);

    @Test
    @Disabled("TODO(trainee): implement EconomyService.runProductionAndUpkeep")
    void farmsProduceFoodAndPlantsProduceWhenUpkeepIsPaid() {
        ResourceBank bank = new ResourceBank(0, 0, 1_000, 1_000);
        List<PlacedBuilding> buildings = List.of(
                new PlacedBuilding("farm", 0, 100),
                new PlacedBuilding("steel_mill", 0, 300));

        economy.runProductionAndUpkeep(bank, buildings, List.of());

        // Expect: farm +1000 food, steel mill pays 25 food then +1000 steel.
        assertThat(bank.steel()).isEqualTo(1_000);
    }

    @Test
    @Disabled("TODO(trainee): implement the no-coal farm penalty")
    void farmsProduceOnlyAQuarterWhenCoalIsZero() {
        ResourceBank bank = new ResourceBank(0, 0, 0, 0);
        economy.runProductionAndUpkeep(bank, List.of(new PlacedBuilding("farm", 0, 100)), List.of());
        // 25% of 1000 => 250 food.
        assertThat(bank.food()).isEqualTo(250);
    }

    @Test
    @Disabled("TODO(trainee): implement gun coal-upkeep shortage")
    void gunThatCannotPayCoalSitsOutNextWave() {
        ResourceBank bank = new ResourceBank(0, 0, 0, 0); // no coal
        List<String> benched = economy.runProductionAndUpkeep(
                bank, List.of(), List.of(new PlacedGun("standard", 0, 0, 750)));
        assertThat(benched).contains("standard");
    }
}
