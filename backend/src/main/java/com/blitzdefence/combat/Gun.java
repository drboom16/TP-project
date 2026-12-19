package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.economy.Cost;
import com.blitzdefence.economy.ResourceBank;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One anti-aircraft gun installed at a fixed point along the corridor.
 *
 * <p>DONE — the defensive half of the combat interaction, and another <b>runtime game
 * entity</b> (not a database row). It demonstrates the three rules from the spec:</p>
 * <ul>
 *   <li><b>range</b> — a bomber is hittable only within {@code rangeTiles} of the gun;</li>
 *   <li><b>targeting</b> — {@link #pickTarget(List)} chooses the bomber furthest along the
 *       corridor (closest to the base), as the spec requires;</li>
 *   <li><b>reload</b> — after firing, the gun cannot fire again until {@code reloadSeconds}
 *       have elapsed (drive this with {@link #tick(double)}).</li>
 * </ul>
 */
public class Gun implements Upkeepable {

    private final String typeId;
    private int damage;
    private double reloadSeconds;
    private final int rangeTiles;
    private final double positionTiles;
    private double cooldownRemaining;
    private int upkeep;
    private long totalCost;

    private final Map<String, Integer> upgradeLevels = new HashMap<>();

    /** Build a gun from its config spec, placed at {@code positionTiles} along the corridor. */
    public Gun(GameConfig.GunSpec spec, double positionTiles) {
        if (spec.damage() <= 0) {
            throw new IllegalArgumentException("damage must be > 0, was " + spec.damage());
        }
        typeId = spec.id();
        damage = spec.damage();
        reloadSeconds = spec.reloadSeconds();
        rangeTiles = spec.rangeTiles();
        this.positionTiles = positionTiles;
        cooldownRemaining = 0;
        upkeep = spec.upkeepCoal();
        totalCost = spec.costSteel();
    }

    /** Advance the reload timer by the given number of seconds. */
    public void tick(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0, was " + seconds);
        }
        cooldownRemaining = Math.max(0, cooldownRemaining - seconds);
    }

    public boolean isReady() {
        return cooldownRemaining <= 0;
    }

    /** True when the bomber is within range of this gun. */
    public boolean inRange(Bomber bomber) {
        return Math.abs(bomber.progressTiles() - positionTiles) <= rangeTiles;
    }

    /**
     * Choose a target from the live bombers: the one furthest along the corridor that is still
     * alive and in range. Empty if there is nothing to shoot.
     */
    public Optional<Bomber> pickTarget(List<Bomber> bombers) {
        return bombers.stream()
                .filter(b -> !b.isDestroyed())
                .filter(this::inRange)
                .max(Comparator.comparingDouble(Bomber::progressTiles));
    }

    /**
     * Fire at a target: apply damage and begin reloading.
     *
     * @return {@code true} if this shot destroyed the bomber
     * @throws IllegalStateException    if the gun is still reloading
     * @throws IllegalArgumentException if the target is out of range
     */
    public boolean fireAt(Bomber target) {
        if (!isReady()) {
            throw new IllegalStateException("gun is still reloading (" + cooldownRemaining + "s left)");
        }
        if (!inRange(target)) {
            throw new IllegalArgumentException("target is out of range");
        }
        target.takeDamage(damage);
        cooldownRemaining = reloadSeconds;
        return target.isDestroyed();
    }

    public boolean upKeep(ResourceBank bank) {
        try {
            bank.spend(new Cost(0, 0, upkeep, 0));
        }  catch (ResourceBank.InsufficientResourcesException e) {
            return false;
        }
        return true;
    }

    public int getUpgradeLevel(String upgradeId) {
        return upgradeLevels.getOrDefault(upgradeId, 0);
    }

    public boolean upgrade(ResourceBank bank, GameConfig.UpgradeSpec spec) {
        int level = getUpgradeLevel(spec.id());

        if (level >= spec.maxLevels()) {
            throw new IllegalStateException("Max upgrade level reached");
        }

        if (!"crew_training".equals(spec.id())
                && !"improved_munitions".equals(spec.id())) {
            throw new IllegalArgumentException("Invalid gun upgrade: " + spec.id());
        }

        long cost = Math.round(totalCost * spec.costFractionOfSpent());

        try {
            bank.spend(new Cost(0, cost, 0, 0));
        } catch (ResourceBank.InsufficientResourcesException e) {
            return false;
        }

        damage = (int) Math.round(damage * spec.damageMultiplierPerLevel());
        reloadSeconds *= spec.reloadMultiplierPerLevel();
        upkeep = (int) Math.round(upkeep * spec.upkeepMultiplierPerLevel());
        totalCost += cost;

        upgradeLevels.put(spec.id(), level + 1);
        return true;
    }

    public String typeId() { return typeId; }
    public int damage() { return damage; }
    public double reloadSeconds() { return reloadSeconds; }
    public int rangeTiles() { return rangeTiles; }
    public double positionTiles() { return positionTiles; }
    public double cooldownRemaining() { return cooldownRemaining; }
    public int upkeep() { return upkeep; }
    public long totalCost() { return totalCost; }
}
