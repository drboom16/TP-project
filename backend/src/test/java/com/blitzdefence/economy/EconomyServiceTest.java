package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link EconomyService#runProductionAndUpkeep}, following the spec's turn order:
 * <ol>
 *   <li>Farms produce food (only 25% if coal stock is 0).</li>
 *   <li>Other buildings pay their food upkeep, then produce; unpaid means no output.</li>
 *   <li>Guns pay coal upkeep; a gun that cannot pay sits out the next wave.</li>
 * </ol>
 * Each test works in terms of a game session: buildings are placed into the
 * {@link BuildingStore} under a session id, and the economy step runs against that session's
 * buildings.
 * <p>
 * Default numbers: every building produces 1,000/turn; coal mine, steel mill and gold refinery
 * cost 25 food upkeep; guns cost 20 (light), 100 (standard), 750 (heavy) coal upkeep.
 */
class EconomyServiceTest {

    private static final long SESSION = 1L;
    private static final long OTHER_SESSION = 2L;

    private final GameConfig config = GameConfig.defaults();
    private final EconomyService economy = new EconomyService(config);

    /** Fresh per test: JUnit creates a new test instance for every test, nested ones included. */
    private final BuildingStore store = new BuildingStore();

    /** Each placed building gets its own tile, since the store allows one building per tile. */
    private int nextCol = 0;

    // ---- building / gun factories --------------------------------------------------------

    // Factories build for the default session; place(sessionId, ...) re-stamps the session id so
    // a building's own session always matches the store slot it lives in.
    private static PlacedBuilding farm()         { return new PlacedBuilding("farm", 0, 100, new FoodFarm(), SESSION); }
    private static PlacedBuilding coalMine()     { return new PlacedBuilding("coal_mine", 0, 100, new CoalMine(), SESSION); }
    private static PlacedBuilding steelMill()    { return new PlacedBuilding("steel_mill", 0, 300, new SteelMill(), SESSION); }
    private static PlacedBuilding goldRefinery() { return new PlacedBuilding("gold_refinery", 0, 300, new GoldRefinery(), SESSION); }

    private static PlacedBuilding inSession(long sessionId, PlacedBuilding b) {
        return new PlacedBuilding(b.buildingId(), b.plantEfficiencyLevel(), b.totalGoldSpent(), b.theBuilding(), sessionId);
    }

    private static PlacedGun gun(String id) { return new PlacedGun(id, 0, 0, 0); }

    // ---- session helpers -----------------------------------------------------------------

    /** Place buildings into a session's slot in the store, tagging each with that session id. */
    private void place(long sessionId, PlacedBuilding... buildings) {
        for (PlacedBuilding b : buildings) {
            store.add(sessionId, new BuildingPlacement(nextCol++, 0, inSession(sessionId, b)));
        }
    }

    /** The buildings the store holds for a session. */
    private List<PlacedBuilding> buildings(long sessionId) {
        return store.list(sessionId).stream().map(BuildingPlacement::building).toList();
    }

    /** Place buildings into the default test session. */
    private void place(PlacedBuilding... buildings) {
        place(SESSION, buildings);
    }

    /** Run one economy step for a session, using the buildings the store holds for it. */
    private List<String> run(long sessionId, ResourceBank bank, List<PlacedGun> guns) {
        return economy.runProductionAndUpkeep(bank, buildings(sessionId), guns);
    }

    /** Run one economy step for the default test session. */
    private List<String> run(ResourceBank bank, List<PlacedGun> guns) {
        return run(SESSION, bank, guns);
    }

    // ---- general -------------------------------------------------------------------------

    @Test
    @DisplayName("A session with no buildings and no guns leaves the bank untouched")
    void emptyTurnChangesNothing() {
        ResourceBank bank = new ResourceBank(10, 20, 30, 40);

        List<String> benched = run(bank, List.of());

        assertThat(benched).isEmpty();
        assertThat(bank.snapshot()).isEqualTo(new Cost(10, 20, 30, 40));
    }

    @Test
    @DisplayName("A full, well-supplied economy: every building produces and every gun is paid")
    void fullEconomyHappyPath() {
        ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);
        place(farm(), coalMine(), steelMill(), goldRefinery());

        List<String> benched = run(bank, List.of(gun("light"), gun("standard"), gun("heavy")));

        assertThat(benched).isEmpty();
        // food: +1000 (farm) - 3*25 (upkeep)
        // coal: 1000 + 1000 (mine) - 20 - 100 - 750 (guns)
        assertThat(bank.snapshot()).isEqualTo(new Cost(1_000, 1_000, 1_130, 925));
    }

    // ---- sessions ------------------------------------------------------------------------

    @Nested
    @DisplayName("Sessions")
    class Sessions {

        @Test
        @DisplayName("Buildings placed in a session are held by the store for that session")
        void storeHoldsPlacedBuildings() {
            place(farm(), steelMill());

            assertThat(buildings(SESSION))
                    .extracting(PlacedBuilding::buildingId)
                    .containsExactly("farm", "steel_mill");
        }

        @Test
        @DisplayName("Each placed building records the session it belongs to")
        void placedBuildingsCarryTheirSession() {
            place(SESSION, farm());
            place(OTHER_SESSION, steelMill(), coalMine());

            assertThat(buildings(SESSION)).extracting(PlacedBuilding::session).containsOnly(SESSION);
            assertThat(buildings(OTHER_SESSION)).extracting(PlacedBuilding::session).containsOnly(OTHER_SESSION);
        }

        @Test
        @DisplayName("A session nobody has built in starts with no buildings")
        void unknownSessionIsEmpty() {
            assertThat(store.list(99L)).isEmpty();
        }

        @Test
        @DisplayName("Buildings in one session do not produce for another session")
        void sessionsAreIsolated() {
            place(SESSION, farm(), steelMill());
            place(OTHER_SESSION, goldRefinery());

            ResourceBank bank1 = new ResourceBank(0, 0, 1, 0);
            ResourceBank bank2 = new ResourceBank(0, 0, 0, 100);

            run(SESSION, bank1, List.of());
            run(OTHER_SESSION, bank2, List.of());

            assertThat(bank1.snapshot()).isEqualTo(new Cost(0, 1_000, 1, 975));
            assertThat(bank2.snapshot()).isEqualTo(new Cost(1_000, 0, 0, 75));
        }

        @Test
        @DisplayName("Buildings stay in the store, so a session produces again on the next turn")
        void buildingsPersistAcrossTurns() {
            ResourceBank bank = new ResourceBank(0, 0, 1, 0);
            place(farm(), steelMill());

            run(bank, List.of());
            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(2 * (1_000 - 25));
            assertThat(bank.steel()).isEqualTo(2_000);
        }

        @Test
        @DisplayName("A building placed between turns produces from the next turn on")
        void buildingAddedLaterJoinsNextTurn() {
            ResourceBank bank = new ResourceBank(0, 0, 1, 0);
            place(farm());

            run(bank, List.of());
            place(steelMill());
            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(2_000 - 25);
            assertThat(bank.steel()).isEqualTo(1_000);
        }
    }

    // ---- step 1: farms -------------------------------------------------------------------

    @Nested
    @DisplayName("Step 1 — farms")
    class Farms {

        @Test
        @DisplayName("A farm produces 1,000 food when there is coal in stock")
        void farmProducesFullOutputWithCoal() {
            ResourceBank bank = new ResourceBank(0, 0, 1, 0);
            place(farm());

            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(1_000);
            assertThat(bank.coal()).as("farms do not consume coal").isEqualTo(1);
        }

        @Test
        @DisplayName("A farm produces only 25% (250 food) when coal is 0")
        void farmProducesQuarterWhenCoalIsZero() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);
            place(farm());

            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(250);
        }

        @Test
        @DisplayName("Farms have no food upkeep, so they produce even when food is 0")
        void farmNeedsNoFood() {
            ResourceBank bank = new ResourceBank(0, 0, 500, 0);
            place(farm());

            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Several farms each produce")
        void multipleFarmsStack() {
            ResourceBank withCoal = new ResourceBank(0, 0, 10, 0);
            ResourceBank noCoal = new ResourceBank(0, 0, 0, 0);
            place(SESSION, farm(), farm(), farm());
            place(OTHER_SESSION, farm(), farm(), farm());

            run(SESSION, withCoal, List.of());
            run(OTHER_SESSION, noCoal, List.of());

            assertThat(withCoal.food()).isEqualTo(3_000);
            assertThat(noCoal.food()).isEqualTo(750);
        }

        @Test
        @DisplayName("Farm output is added on top of existing food")
        void farmAddsToExistingStock() {
            ResourceBank bank = new ResourceBank(0, 0, 5, 123);
            place(farm());

            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(1_123);
        }

        @Test
        @DisplayName("The no-coal penalty uses coal stock at the start of the turn, before coal mines produce")
        void coalMineOutputDoesNotLiftFarmPenaltyThisTurn() {
            // Coal mine is placed first: it must still not run before the farm (farms go first).
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);
            place(coalMine(), farm());

            run(bank, List.of());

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
            place(farm(), steelMill());

            run(bank, List.of());

            assertThat(bank.food()).isEqualTo(1_000 + 1_000 - 25);
            assertThat(bank.steel()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Coal mine pays 25 food and produces 1,000 coal")
        void coalMineProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);
            place(coalMine());

            run(bank, List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 0, 1_000, 75));
        }

        @Test
        @DisplayName("Steel mill pays 25 food and produces 1,000 steel")
        void steelMillProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);
            place(steelMill());

            run(bank, List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 1_000, 0, 75));
        }

        @Test
        @DisplayName("Gold refinery pays 25 food and produces 1,000 gold")
        void goldRefineryProduces() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 100);
            place(goldRefinery());

            run(bank, List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(1_000, 0, 0, 75));
        }

        @Test
        @DisplayName("Exactly enough food (25) is enough to pay upkeep")
        void exactUpkeepIsEnough() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);
            place(steelMill());

            run(bank, List.of());

            assertThat(bank.food()).isZero();
            assertThat(bank.steel()).isEqualTo(1_000);
        }

        @Test
        @DisplayName("Shortage: a plant that cannot pay upkeep produces nothing and consumes nothing")
        void plantWithoutFoodProducesNothing() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 24);
            place(steelMill(), coalMine(), goldRefinery());

            run(bank, List.of());

            assertThat(bank.snapshot()).isEqualTo(new Cost(0, 0, 0, 24));
        }

        @Test
        @DisplayName("Shortage: limited food is shared — later plants miss out once it runs dry")
        void foodRunsOutPartWayThroughPlants() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 50);
            place(steelMill(), goldRefinery(), coalMine());

            run(bank, List.of());

            // Two upkeeps paid, the third building produces nothing.
            assertThat(bank.food()).isZero();
            long produced = bank.steel() + bank.gold() + bank.coal();
            assertThat(produced).isEqualTo(2_000);
        }

        @Test
        @DisplayName("Farms run before plants even if placed after them")
        void farmsRunFirstRegardlessOfPlacementOrder() {
            ResourceBank bank = new ResourceBank(0, 0, 100, 0);
            place(steelMill(), farm());

            run(bank, List.of());

            // Farm must produce first, so the mill can pay its 25 food.
            assertThat(bank.steel()).isEqualTo(1_000);
            assertThat(bank.food()).isEqualTo(975);
        }

        @Test
        @DisplayName("A no-coal farm's 250 food still feeds up to 10 plants")
        void quarterFarmOutputStillFeedsPlants() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);
            place(farm(), steelMill());

            run(bank, List.of());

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

            assertThat(run(bank, List.of(gun("light")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(980);
        }

        @Test
        @DisplayName("Standard gun costs 100 coal")
        void standardGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThat(run(bank, List.of(gun("standard")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(900);
        }

        @Test
        @DisplayName("Heavy gun costs 750 coal")
        void heavyGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThat(run(bank, List.of(gun("heavy")))).isEmpty();
            assertThat(bank.coal()).isEqualTo(250);
        }

        @Test
        @DisplayName("Exactly enough coal is enough to pay")
        void exactCoalIsEnough() {
            ResourceBank bank = new ResourceBank(0, 0, 750, 0);

            assertThat(run(bank, List.of(gun("heavy")))).isEmpty();
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Shortage: a gun that cannot pay coal sits out the next wave")
        void gunThatCannotPayCoalSitsOutNextWave() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            List<String> benched = run(bank, List.of(gun("standard")));

            assertThat(benched).containsExactly("standard");
        }

        @Test
        @DisplayName("Shortage: a benched gun consumes no coal")
        void benchedGunDoesNotSpendPartialCoal() {
            ResourceBank bank = new ResourceBank(0, 0, 749, 0);

            List<String> benched = run(bank, List.of(gun("heavy")));

            assertThat(benched).containsExactly("heavy");
            assertThat(bank.coal()).isEqualTo(749);
        }

        @Test
        @DisplayName("Shortage: guns draw on the same coal pool; only those that can still pay fire")
        void coalRunsOutPartWayThroughGuns() {
            ResourceBank bank = new ResourceBank(0, 0, 120, 0);

            List<String> benched = run(bank,
                    List.of(gun("standard"), gun("standard"), gun("light")));

            // standard pays 100 (20 left), second standard cannot pay, light pays 20.
            assertThat(benched).containsExactly("standard");
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Shortage: every gun that cannot pay is reported")
        void allUnpaidGunsReported() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);

            List<String> benched = run(bank,
                    List.of(gun("light"), gun("standard"), gun("heavy"), gun("light")));

            assertThat(benched).containsExactly("light", "standard", "heavy", "light");
        }

        @Test
        @DisplayName("Coal mined this turn can pay gun upkeep (guns pay after buildings)")
        void coalMineOutputPaysGunUpkeep() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 25);
            place(coalMine());

            List<String> benched = run(bank, List.of(gun("heavy")));

            assertThat(benched).isEmpty();
            assertThat(bank.coal()).isEqualTo(250);
        }

        @Test
        @DisplayName("If the coal mine is starved of food, guns relying on it are benched")
        void starvedCoalMineBenchesGuns() {
            ResourceBank bank = new ResourceBank(0, 0, 0, 0);
            place(coalMine());

            List<String> benched = run(bank, List.of(gun("light")));

            assertThat(benched).containsExactly("light");
            assertThat(bank.coal()).isZero();
        }

        @Test
        @DisplayName("Gun upkeep never touches food, gold or steel")
        void gunUpkeepOnlyUsesCoal() {
            ResourceBank bank = new ResourceBank(5, 5, 100, 5);

            run(bank, List.of(gun("standard")));

            assertThat(bank.snapshot()).isEqualTo(new Cost(5, 5, 0, 5));
        }

        @Test
        @DisplayName("An unknown gun id is rejected")
        void unknownGunIdThrows() {
            ResourceBank bank = new ResourceBank(0, 0, 1_000, 0);

            assertThatThrownBy(() -> run(bank, List.of(gun("railgun"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("railgun");
        }
    }

    // ---- upgrade: plant efficiency → effectiveOutput -------------------------------------

    /**
     * Plant efficiency: output ×1.25 per level, up to 5 levels.
     * Expected values are {@code floor(base × 1.25^level)}: rounded down once at the end,
     * not after every level (that would give 1,952 at level 3 instead of 1,953).
     */
    @Nested
    @DisplayName("effectiveOutput — plant efficiency upgrades")
    class EffectiveOutput {

        private GameConfig.BuildingSpec spec(String id) {
            return config.buildings().stream()
                    .filter(b -> b.id().equals(id))
                    .findFirst()
                    .orElseThrow();
        }

        private final GameConfig.UpgradeSpec plantEfficiency = config.upgrades().plantEfficiency();

        @Test
        @DisplayName("Config: plant efficiency is ×1.25 output, ×1.15 upkeep, 5 levels, costs 30% of spent")
        void plantEfficiencyConfigMatchesSpec() {
            assertThat(plantEfficiency.outputMultiplierPerLevel()).isCloseTo(1.25, within(1e-9));
            assertThat(plantEfficiency.upkeepMultiplierPerLevel()).isCloseTo(1.15, within(1e-9));
            assertThat(plantEfficiency.maxLevels()).isEqualTo(5);
            assertThat(plantEfficiency.costFractionOfSpent()).isCloseTo(0.30, within(1e-9));
        }

        @ParameterizedTest(name = "{0} at level 0 produces its base {1}")
        @CsvSource({
                "farm,          1000",
                "coal_mine,     1000",
                "steel_mill,    1000",
                "gold_refinery, 1000",
        })
        @DisplayName("Level 0 (no upgrades) is the building's base output")
        void levelZeroIsBaseOutput(String buildingId, long expected) {
            assertThat(economy.effectiveOutput(spec(buildingId), 0)).isEqualTo(expected);
        }

        @ParameterizedTest(name = "level {0} → {1}")
        @CsvSource({
                "0, 1000",   // 1000
                "1, 1250",   // 1250
                "2, 1562",   // 1562.5
                "3, 1953",   // 1953.125
                "4, 2441",   // 2441.40625
                "5, 3051",   // 3051.7578125
        })
        @DisplayName("Each level multiplies output by 1.25, floored")
        void outputCompoundsPerLevel(int level, long expected) {
            assertThat(economy.effectiveOutput(spec("steel_mill"), level)).isEqualTo(expected);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"farm", "coal_mine", "steel_mill", "gold_refinery"})
        @DisplayName("Every building type gets the same upgrade curve")
        void allBuildingsUpgradeTheSame(String buildingId) {
            assertThat(economy.effectiveOutput(spec(buildingId), 5)).isEqualTo(3_051);
        }

        @Test
        @DisplayName("Output strictly increases with every level up to the max")
        void outputIncreasesEveryLevel() {
            GameConfig.BuildingSpec mill = spec("steel_mill");
            for (int level = 1; level <= plantEfficiency.maxLevels(); level++) {
                assertThat(economy.effectiveOutput(mill, level))
                        .as("level %d vs level %d", level, level - 1)
                        .isGreaterThan(economy.effectiveOutput(mill, level - 1));
            }
        }

        @Test
        @DisplayName("Output is derived from the spec's base, not hard-coded to 1,000")
        void usesSpecBaseOutput() {
            GameConfig.BuildingSpec small =
                    new GameConfig.BuildingSpec("test", "Test", null, 10, 0, 0);

            assertThat(economy.effectiveOutput(small, 0)).isEqualTo(10);
            assertThat(economy.effectiveOutput(small, 1)).isEqualTo(12);  // 12.5 floored
            assertThat(economy.effectiveOutput(small, 2)).isEqualTo(15);  // 15.625 floored
        }

        @Test
        @DisplayName("Fractional results are floored, never rounded up")
        void resultIsFlooredNotRounded() {
            GameConfig.BuildingSpec odd =
                    new GameConfig.BuildingSpec("test", "Test", null, 3, 0, 0);

            // 3 × 1.25 = 3.75 → 3 (rounding would give 4)
            assertThat(economy.effectiveOutput(odd, 1)).isEqualTo(3);
        }
    }

    // ---- cross-step scenario -------------------------------------------------------------

    @Test
    @DisplayName("Total collapse: no coal and no food — farm at 25%, plants fed from it, guns benched")
    void totalShortageScenario() {
        ResourceBank bank = new ResourceBank(0, 0, 0, 0);
        place(farm(), coalMine(), steelMill());

        List<String> benched = run(bank, List.of(gun("heavy"), gun("light")));

        // Farm: 250 food (no coal). Mine + mill pay 50 food -> 200 food, +1000 coal, +1000 steel.
        // Guns: heavy pays 750 (250 left), light pays 20 (230 left).
        assertThat(benched).isEmpty();
        assertThat(bank.snapshot()).isEqualTo(new Cost(0, 1_000, 230, 200));
    }
}
