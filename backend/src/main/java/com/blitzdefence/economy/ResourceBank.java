package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.ResourceType;

/**
 * A mutable wallet holding the four resources.
 *
 * <p>DONE — this is a complete, tested building block (see {@code ResourceBankTest}). The
 * trainees' {@link EconomyService} uses it to run production, upkeep and shortages. Study the
 * {@link #canAfford} / {@link #spend} pair: that is the pattern every "check the cost first"
 * flow should follow.</p>
 */
public class ResourceBank {

    private long gold;
    private long steel;
    private long coal;
    private long food;

    public ResourceBank(long gold, long steel, long coal, long food) {
        this.gold = gold;
        this.steel = steel;
        this.coal = coal;
        this.food = food;
    }

    /** Start a bank from the configured starting stock. */
    public static ResourceBank startingStock(GameConfig config) {
        GameConfig.Resources s = config.startingStock();
        return new ResourceBank(s.gold(), s.steel(), s.coal(), s.food());
    }

    public long get(ResourceType type) {
        return switch (type) {
            case GOLD -> gold;
            case STEEL -> steel;
            case COAL -> coal;
            case FOOD -> food;
        };
    }

    public long gold()  { return gold; }
    public long steel() { return steel; }
    public long coal()  { return coal; }
    public long food()  { return food; }

    /** True if every component of the cost can be paid from the current balances. */
    public boolean canAfford(Cost cost) {
        return gold >= cost.gold()
                && steel >= cost.steel()
                && coal >= cost.coal()
                && food >= cost.food();
    }

    /**
     * Deduct the cost. Throws {@link InsufficientResourcesException} (and changes nothing) if
     * it cannot be fully paid.
     */
    public void spend(Cost cost) {
        if (!canAfford(cost)) {
            throw new InsufficientResourcesException(cost, snapshot());
        }
        gold -= cost.gold();
        steel -= cost.steel();
        coal -= cost.coal();
        food -= cost.food();
    }

    /** Credit a single resource (e.g. production output or a refund). */
    public void add(ResourceType type, long amount) {
        switch (type) {
            case GOLD -> gold += amount;
            case STEEL -> steel += amount;
            case COAL -> coal += amount;
            case FOOD -> food += amount;
        }
    }

    /** Credit a whole bundle (e.g. a scrap refund). */
    public void add(Cost amount) {
        gold += amount.gold();
        steel += amount.steel();
        coal += amount.coal();
        food += amount.food();
    }

    /** Immutable view of the current balances. */
    public Cost snapshot() {
        return new Cost(gold, steel, coal, food);
    }

    /** Thrown when a spend is attempted that the bank cannot cover. */
    public static class InsufficientResourcesException extends RuntimeException {
        public InsufficientResourcesException(Cost requested, Cost available) {
            super("Cannot afford " + requested + " with balance " + available);
        }
    }
}
