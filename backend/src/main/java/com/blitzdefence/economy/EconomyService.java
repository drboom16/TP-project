package com.blitzdefence.economy;

import com.blitzdefence.combat.Gun;
import com.blitzdefence.config.GameConfig;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.ArrayList;
import com.blitzdefence.combat.Upkeepable;

/**
 * Runs production, upkeep and shortages at the end of a wave.
 *
 * <p>TODO(trainee 1 — economy) — this is the heart of the economy task and is intentionally left
 * for you. The building blocks you need are already done: {@link ResourceBank}, {@link Cost},
 * {@link PlacedBuilding}, {@link PlacedGun} and every number in {@link GameConfig}.</p>
 *
 * <p>Implement the spec turn order exactly:</p>
 * <ol>
 *   <li><b>Farms produce</b> food. If coal stock is 0, farms produce only 25%
 *       ({@code economyRules().farmOutputFactorWhenNoCoal()}).</li>
 *   <li><b>Other buildings pay their food upkeep, then produce.</b> A building whose food
 *       upkeep cannot be paid produces nothing this turn.</li>
 *   <li><b>Guns pay their coal upkeep.</b> A gun whose coal upkeep cannot be paid "sits out"
 *       the next wave (record that so the combat layer can skip it).</li>
 * </ol>
 *
 * <p>Write {@code EconomyServiceTest} alongside this (there is a disabled skeleton already).
 * Cover: normal production, the no-coal farm penalty, and each shortage branch.</p>
 */
@Service
public class EconomyService {

    private final GameConfig config;

    public EconomyService(GameConfig config) {
        this.config = config;
    }

    /**
     * Apply one post-wave economy step in place on {@code bank}.
     *
     * @return the ids of guns that could not pay upkeep and must sit out the next wave
     */
    public List<String> runProductionAndUpkeep(
            ResourceBank bank,
            List<PlacedBuilding> buildings,
            List<PlacedGun> guns) {
        // TODO(trainee): implement the three-step turn order described in the class javadoc.
        List<String> stoppedGuns = new ArrayList<>();
        for (PlacedBuilding theBuilding : buildings) {
            if (returnBuilding(theBuilding) instanceof FoodFarm) {
                returnBuilding(theBuilding).produce(bank);
            }
        }

        for (PlacedBuilding theBuilding : buildings) {
            if (!(returnBuilding(theBuilding) instanceof FoodFarm)) {
                returnBuilding(theBuilding).produce(bank);
            }
        }

        for (PlacedGun theGun : guns) {
            Upkeepable thisGun = new Gun(findGun(theGun.gunId()), 0.0);
            if (!thisGun.upKeep(bank)) {
                stoppedGuns.add(theGun.gunId());
            }
        }
        return stoppedGuns;
    }

    public Produceable returnBuilding(PlacedBuilding building) {
        return building.theBuilding();
    }



    /**
     * Effective per-turn output of a plant after {@code plantEfficiencyLevel} upgrades.
     * Output is multiplied by {@code outputMultiplierPerLevel} once per level.
     */
    public long effectiveOutput(GameConfig.BuildingSpec spec, int plantEfficiencyLevel) {


        // TODO(trainee): base = spec.producesPerTurn(); multiply by 1.25 per level, floor it.
        throw new UnsupportedOperationException("EconomyService.effectiveOutput not implemented yet");
    }

    /**
     * Effective food upkeep of a building after {@code plantEfficiencyLevel} upgrades
     * (upkeep is multiplied by {@code upkeepMultiplierPerLevel} once per level).
     */
    public long effectiveUpkeepFood(GameConfig.BuildingSpec spec, int plantEfficiencyLevel) {
        // TODO(trainee): base = spec.upkeepFood(); multiply by 1.15 per level, round as you see fit.
        throw new UnsupportedOperationException("EconomyService.effectiveUpkeepFood not implemented yet");
    }

    private GameConfig.GunSpec findGun(String gunId) {
        return config.guns().stream()
                .filter(g -> g.id().equals(gunId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown gun id: " + gunId));
    }
}
