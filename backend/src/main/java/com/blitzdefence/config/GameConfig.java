package com.blitzdefence.config;

import com.blitzdefence.domain.ResourceType;

import java.util.List;

/**
 * THE single config file. Every number from the spec lives here and nowhere else.
 *
 * <p>DONE — this is the shared "do this together first" task from the spec: "put every number
 * above in one config file". It is exposed to the frontend at {@code GET /api/config}, so the
 * Phaser client and the Java rules engine always agree on the numbers.</p>
 *
 * <p>If a balance value needs tuning during playtesting, change it here only.</p>
 */
public record GameConfig(
        int baseHp,
        DefenceLines defenceLines,
        Resources startingStock,
        List<BomberSpec> bombers,
        List<GunSpec> guns,
        List<BuildingSpec> buildings,
        Upgrades upgrades,
        List<WaveSpec> waves,
        EndlessScaling endlessScaling,
        RepairCost repairPerHp,
        EconomyRules economyRules
) {

    // ----- Nested value types -------------------------------------------------------------

    /** Five lines, 100 HP each, four gun slots each. The base has HP but no slots. */
    public record DefenceLines(int count, int hpEach, int gunSlotsPerLine) {}

    /** A bundle of the four resources — used for stock, costs and refunds. */
    public record Resources(long gold, long steel, long coal, long food) {}

    public record BomberSpec(
            String id,
            String name,
            String aircraft,
            int hp,
            int bombDamage,
            double speedTilesPerSecond,
            int power
    ) {}

    public record GunSpec(
            String id,
            String name,
            String gun,
            int damage,
            double reloadSeconds,
            int rangeTiles,
            int costSteel,
            int upkeepCoal
    ) {}

    public record BuildingSpec(
            String id,
            String name,
            ResourceType produces,
            long producesPerTurn,
            int costGold,
            int upkeepFood
    ) {}

    /**
     * An upgrade track. Multipliers that do not apply to a given upgrade are {@code 1.0}.
     * {@code costFractionOfSpent} is the fraction of everything spent on that building/gun so far.
     */
    public record UpgradeSpec(
            String id,
            String name,
            int maxLevels,
            double costFractionOfSpent,
            double outputMultiplierPerLevel,
            double upkeepMultiplierPerLevel,
            double reloadMultiplierPerLevel,
            double damageMultiplierPerLevel
    ) {}

    public record Upgrades(
            UpgradeSpec plantEfficiency,
            UpgradeSpec crewTraining,
            UpgradeSpec improvedMunitions
    ) {}

    /** The scripted composition of a numbered wave. */
    public record WaveSpec(int wave, int light, int standard, int heavy, int totalPower) {}

    /** How endless waves (from wave 11) grow. */
    public record EndlessScaling(double powerGrowthPerWave, int firstEndlessWave) {}

    /** Cost to repair 1 HP of the base or a standing line. */
    public record RepairCost(long gold, long steel, long coal, long food) {}

    public record EconomyRules(
            double scrapRefundFraction,
            double destroyedLineGunRefundFraction,
            double farmOutputFactorWhenNoCoal,
            long clearSceneryGoldPerTile
    ) {}

    // ----- The actual spec numbers --------------------------------------------------------

    /** Power values per bomber type, reused to validate wave totals. */
    public static final int POWER_LIGHT = 1;
    public static final int POWER_STANDARD = 2;
    public static final int POWER_HEAVY = 7;

    /**
     * Build the default rule set straight from the spec.
     */
    public static GameConfig defaults() {
        return new GameConfig(
                100, // base HP
                new DefenceLines(5, 100, 4),
                new Resources(1_000, 2_000, 1_000, 500),
                List.of(
                        //              id          name        aircraft           hp  dmg  speed power
                        new BomberSpec("light",    "Light",    "Dornier Do 17",   20,   5, 0.75, POWER_LIGHT),
                        new BomberSpec("standard", "Standard", "Heinkel He 111",  40,  10, 1.00, POWER_STANDARD),
                        new BomberSpec("heavy",    "Heavy",    "Dornier Do 217", 150,  20, 1.25, POWER_HEAVY)
                ),
                List.of(
                        //           id          name        gun              dmg reload range costSteel upkeepCoal
                        new GunSpec("light",    "Light",    "Bofors 40 mm",    1, 0.5, 2,  200,  20),
                        new GunSpec("standard", "Standard", "QF 3.7-inch",    10, 3.0, 4,  750, 100),
                        new GunSpec("heavy",    "Heavy",    "QF 4.5-inch",    25, 6.0, 6, 4000, 750)
                ),
                List.of(
                        //                id            name            produces              perTurn costGold upkeepFood
                        new BuildingSpec("farm",         "Farm",          ResourceType.FOOD,  1_000, 100,  0),
                        new BuildingSpec("coal_mine",    "Coal mine",     ResourceType.COAL,  1_000, 100, 25),
                        new BuildingSpec("steel_mill",   "Steel mill",    ResourceType.STEEL, 1_000, 300, 25),
                        new BuildingSpec("gold_refinery","Gold refinery", ResourceType.GOLD,  1_000, 300, 25)
                ),
                new Upgrades(
                        //              id                 name               lvl costFrac out    upkeep reload dmg
                        new UpgradeSpec("plant_efficiency",  "Plant efficiency",  5, 0.30, 1.25, 1.15, 1.00, 1.00),
                        new UpgradeSpec("crew_training",     "Crew training",     3, 0.40, 1.00, 1.00, 0.85, 1.00),
                        new UpgradeSpec("improved_munitions","Improved munitions",2, 0.40, 1.00, 1.00, 1.00, 1.20)
                ),
                scriptedWaves(),
                new EndlessScaling(0.10, 11),
                new RepairCost(10_000, 10_000, 10_000, 10_000),
                new EconomyRules(0.50, 0.50, 0.25, 150)
        );
    }

    /** Waves 1–10 exactly as tabulated in the spec. */
    private static List<WaveSpec> scriptedWaves() {
        return List.of(
                new WaveSpec(1,  4, 0, 0, 4),
                new WaveSpec(2,  4, 1, 0, 6),
                new WaveSpec(3,  4, 2, 0, 8),
                new WaveSpec(4,  2, 4, 0, 10),
                new WaveSpec(5,  2, 2, 1, 13),
                new WaveSpec(6,  4, 6, 0, 16),
                new WaveSpec(7,  2, 2, 2, 20),
                new WaveSpec(8,  5, 3, 2, 25),
                new WaveSpec(9,  6, 5, 2, 30),
                new WaveSpec(10, 6, 5, 3, 37)
        );
    }
}
