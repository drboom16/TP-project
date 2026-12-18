package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link EconomyService#runProductionAndUpkeep}, following the spec's turn order:
 * <ol>
 *   <li>Farms produce food (only 25% if coal stock is 0).</li>
 *   <li>Other buildings pay their food upkeep, then produce; unpaid means no output.</li>
 *   <li>Guns pay coal upkeep; a gun that cannot pay sits out the next wave.</li>
 * </ol>
 * Default numbers: every building produces 1,000/turn; coal mine, steel mill and gold refinery
 * cost 25 food upkeep; guns cost 20 (light), 100 (standard), 750 (heavy) coal upkeep.
 */
class EconomyServiceTest {

    private final GameConfig config = GameConfig.defaults();
    private final EconomyService economy = new EconomyService(config);

    // ---- helpers -------------------------------------------------------------------------

    private static PlacedBuilding farm()         { return new PlacedBuilding("farm", 0, 100, new FoodFarm()); }
    private static PlacedBuilding coalMine()     { return new PlacedBuilding("coal_mine", 0, 100, new CoalMine()); }
    private static PlacedBuilding steelMill()    { return new PlacedBuilding("steel_mill", 0, 300, new SteelMill()); }
    private static PlacedBuilding goldRefinery() { return new PlacedBuilding("gold_refinery", 0, 300, new GoldRefinery()); }

    private static PlacedGun gun(String id) { return new PlacedGun(id, 0, 0, 0); }

    private List<String> run(ResourceBank bank, List<PlacedBuilding> buildings, List<PlacedGun> guns) {
        return economy.runProductionAndUpkeep(bank, buildings, guns);
    }

    // ---- general -------------------------------------------------------------------------

    @Test
    @DisplayName("No buildings and no guns leaves the bank untouched")
    void emptyTurnChangesNothing() {
        ResourceBank bank = new ResourceBank(10, 20, 30, 40);

        List<String> benched = run(bank, List.of(), List.of());

        assertThat(benched).isEmpty();
        assertThat(bank.snapshot()).isEqualTo(new Cost(10, 20, 30, 40));
    }

    @Test
    @DisplayName("A full, well-supplied economy: every building produces and every gun is paid")
    void fullEconomyHappyPath() {
        ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

        List<String> benched = run(bank,
                List.of(farm(), coalMine(), steelMill(), goldRefinery()),
                List.of(gun("light"), gun("standard"), gun("heavy")));

        assertThat(benched).isEmpty();
        // food: +1000 (farm) - 3*25 (upkeep)
        // coal: 1000 + 1000 (mine) - 20 - 100 - 750 (guns)
        assertThat(bank.snapshot()).isEqualTo(new Cost(1_000, 1_000, 1_130, 925));
    }

    // ---- step 1: farms -------------------------------------------------------------------

    @Nested
    @DisplayName("Step 1 — farms")
    class Farms {

        @Test
        @DisplayName("A farm produces 1,000 food when there is coal in stock")
        void farmProducesFullOutputWithCoal() {
            ResourceBank bank = new ResourceBank(0, 0, 1, 0);

            run(bank, List.of(farm()), List.of());

            assertThat(bank.food()).isEqualTo(1_000);
            assertThat(bank.coal()).as("farms do not consume coal").isEqualTo(1);
        }

        @Test
        @DisplayName("A farm produces only 25% (250 food) when coal is 0")
        void farmProducesQuarterWhenCoalIsZero() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            run(bank, List.of(farm()), List.of());

            assertThat(bank.food()).isEqualTo(250);
        }

        @Test
        @DisplayName("Farms have no food upkeep, so they produce even when food is 0")
        void farmNeedsNoFood() {
            ResourceBank bank = new ResourceBank(0, 0, 500, 0);

            run(bank, List.of(farm()), List.of());

            assertThat(bank.food()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Several farms each produce")
        void multipleFarmsStack() {
            ResourceBank withCoal = new ResourceBank(0, 0, 10, 0);
            ResourceBank noCoal = new ResourceBank(0, 0, 0, 0);

            run(withCoal, List.of(farm(), farm(), farm()), List.of());
            run(noCoal, List.of(farm(), farm(), farm()), List.of());

            assertThat(withCoal.food()).isEqualTo(3_000);
            assertThat(noCoal.food()).isEqualTo(750);
        }

        @Test
        @DisplayName("Farm output is added on top of existing food")
        void farmAddsToExistingStock() {
            ResourceBank bank = new ResourceBank(0, 0, 5, 123);

            run(bank, List.of(farm()), List.of());

            assertThat(bank.food()).isEqualTo(1_123);
        }

        @Test
        @DisplayName("The no-coal penalty uses coal stock at the start of the turn, before coal mines produce")
        void coalMineOutputDoesNotLiftFarmPenaltyThisTurn() {
            // Coal mine is listed first: it must still not run before the farm (farms go first).
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);

            run(bank, List.of(coalMine(), farm()), List.of());

            // Farm: coal 0 -> +250 food. Mine: pays 25 food -> +1000 coal.
            assertThat(bank.food()).isEqualTo(250);
            assertThat(bank.coal()).isEqualTo(1_000);
        }
    }

    // ---- step 2: other buildings ---------------------------------------------------------

    @Nested
    @DisplayName("Step 2 — other buildings pay food upkeep, then produce")
    class Plants {

        @Test
        @DisplayName("Farm food is available to pay plant upkeep in the same turn")
        void farmsProduceFoodAndPlantsProduceWhenUpkeepIsPaid() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 1_000);

            run(bank, List.of(farm(), steelMill()), List.of());

            assertThat(bank.food()).isEqualTo(1_000 + 1_000 - 25);
            assertThat(bank.steel()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Coal mine pays 25 food and produces 1,000 coal")
        void coalMineProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);

            run(bank, List.of(coalMine()), List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 0, 1_000, 75));
        }

        @Test
        @DisplayName("Steel mill pays 25 food and produces 1,000 steel")
        void steelMillProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);

            run(bank, List.of(steelMill()), List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 1_000, 0, 75));
        }

        @Test
        @DisplayName("Gold refinery pays 25 food and produces 1,000 gold")
        void goldRefineryProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);

            run(bank, List.of(goldRefinery()), List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(1_000, 0, 0, 75));
        }

        @Test
        @DisplayName("Exactly enough food (25) is enough to pay upkeep")
        void exactUpkeepIsEnough() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);

            run(bank, List.of(steelMill()), List.of());

            assertThat(bank.food()).isZero();
            assertThat(bank.steel()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Shortage: a plant that cannot pay upkeep produces nothing and consumes nothing")
        void plantWithoutFoodProducesNothing() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 24);

            run(bank, List.of(steelMill(), coalMine(), goldRefinery()), List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 0, 0, 24));
        }

        @Test
        @DisplayName("Shortage: limited food is shared — later plants miss out once it runs dry")
        void foodRunsOutPartWayThroughPlants() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 50);

            run(bank, List.of(steelMill(), goldRefinery(), coalMine()), List.of());

            // Two upkeeps paid, the third building produces nothing.
            assertThat(bank.food()).isZero();
            long produced = bank.steel() + bank.gold() + bank.coal();
            assertThat(produced).isEqualTo(2_000);
        }

        @Test
        @DisplayName("Farms run before plants even if listed after them")
        void farmsRunFirstRegardlessOfListOrder() {
            ResourceBank bank = new ResourceBank(0, 0, 100, 0);

            run(bank, List.of(steelMill(), farm()), List.of());

            // Farm must produce first, so the mill can pay its 25 food.
            assertThat(bank.steel()).isEqualTo(1_000);
            assertThat(bank.food()).isEqualTo(975);
        }

        @Test
        @DisplayName("A no-coal farm's 250 food still feeds up to 10 plants")
        void quarterFarmOutputStillFeedsPlants() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            run(bank, List.of(farm(), steelMill()), List.of());

            assertThat(bank.food()).isEqualTo(225);
            assertThat(bank.steel()).isEqualTo(1_000);
        }
    }

    // ---- step 3: guns --------------------------------------------------------------------

    @Nested
    @DisplayName("Step 3 — guns pay coal upkeep")
    class Guns {

        @Test
        @DisplayName("Light gun costs 20 coal")
        void lightGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThat(run(bank, List.of(), List.of(gun("light")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(980);
        }

        @Test
        @DisplayName("Standard gun costs 100 coal")
        void standardGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThat(run(bank, List.of(), List.of(gun("standard")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(900);
        }

        @Test
        @DisplayName("Heavy gun costs 750 coal")
        void heavyGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThat(run(bank, List.of(), List.of(gun("heavy")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(250);
        }

        @Test
        @DisplayName("Exactly enough coal is enough to pay")
        void exactCoalIsEnough() {
            ResourceBank bank = new ResourceBank(0, 0, 750, 0);

            assertThat(run(bank, List.of(), List.of(gun("heavy")))).isEmpty();
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Shortage: a gun that cannot pay coal sits out the next wave")
        void gunThatCannotPayCoalSitsOutNextWave() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            List<String> benched = run(bank, List.of(), List.of(gun("standard")));

            assertThat(benched).containsExactly("standard");
        }

        @Test
        @DisplayName("Shortage: a benched gun consumes no coal")
        void benchedGunDoesNotSpendPartialCoal() {
            ResourceBank bank = new ResourceBank(0, 0, 749, 0);

            List<String> benched = run(bank, List.of(), List.of(gun("heavy")));

            assertThat(benched).containsExactly("heavy");
            assertThat(bank.coal()).isEqualTo(749);
        }

        @Test
        @DisplayName("Shortage: guns draw on the same coal pool; only those that can still pay fire")
        void coalRunsOutPartWayThroughGuns() {
            ResourceBank bank = new ResourceBank(0, 0, 120, 0);

            List<String> benched = run(bank, List.of(),
                    List.of(gun("standard"), gun("standard"), gun("light")));

            // standard pays 100 (20 left), second standard cannot pay, light pays 20.
            assertThat(benched).containsExactly("standard");
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Shortage: every gun that cannot pay is reported")
        void allUnpaidGunsReported() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            List<String> benched = run(bank, List.of(),
                    List.of(gun("light"), gun("standard"), gun("heavy"), gun("light")));

            assertThat(benched).containsExactly("light", "standard", "heavy", "light");
        }

        @Test
        @DisplayName("Coal mined this turn can pay gun upkeep (guns pay after buildings)")
        void coalMineOutputPaysGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);

            List<String> benched = run(bank, List.of(coalMine()), List.of(gun("heavy")));

            assertThat(benched).isEmpty();
            assertThat(bank.coal()).isEqualTo(250);
        }

        @Test
        @DisplayName("If the coal mine is starved of food, guns relying on it are benched")
        void starvedCoalMineBenchesGuns() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            List<String> benched = run(bank, List.of(coalMine()), List.of(gun("light")));

            assertThat(benched).containsExactly("light");
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Gun upkeep never touches food, gold or steel")
        void gunUpkeepOnlyUsesCoal() {
            ResourceBank bank = new ResourceBank(5, 5, 100, 5);

            run(bank, List.of(), List.of(gun("standard")));

            assertThat(bank.snapshot()).isEqualTo(new Cost(5, 5, 0, 5));
        }

        @Test
        @DisplayName("An unknown gun id is rejected")
        void unknownGunIdThrows() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThatThrownBy(() -> run(bank, List.of(), List.of(gun("railgun"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("railgun");
        }
    }

    // ---- cross-step scenario -------------------------------------------------------------

    @Test
    @DisplayName("Total collapse: no coal and no food — farm at 25%, plants fed from it, guns benched")
    void totalShortageScenario() {
        ResourceBank bank = new ResourceBank(0, 0, 0, 0);

        List<String> benched = run(bank,
                List.of(farm(), coalMine(), steelMill()),
                List.of(gun("heavy"), gun("light")));

        // Farm: 250 food (no coal). Mine + mill pay 50 food -> 200 food, +1000 coal, +1000 steel.
        // Guns: heavy pays 750 (250 left), light pays 20 (230 left).
        assertThat(benched).isEmpty();
        assertThat(bank.snapshot()).isEqualTo(new Cost(0, 1_000, 230, 200));
    }
}
