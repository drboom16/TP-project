package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.springframework.stereotype.Service;

/**
 * Construction, upgrades, selling and repair costs. Every number comes from {@link GameConfig}.
 */
@Service
public class BuildService {

    private final GameConfig config;

    public BuildService(GameConfig config) {
        this.config = config;
    }

    /**
     * DONE — cost to repair {@code hp} points of the base or a standing line: the per-HP
     * repair cost (10,000 of each resource) multiplied by the number of HP.
     */
    public Cost repairCost(int hp) {
        if (hp < 0) {
            throw new IllegalArgumentException("hp must be >= 0, was " + hp);
        }
        GameConfig.RepairCost per = config.repairPerHp();
        return new Cost(
                per.gold() * hp,
                per.steel() * hp,
                per.coal() * hp,
                per.food() * hp);
    }

    /**
     * Refund for selling/scrapping something: 50% of everything spent on it
     * ({@code economyRules().scrapRefundFraction()}).
     */
    public Cost sellRefund(Cost totalSpent) {
        if (totalSpent.gold() < 0 || totalSpent.steel() < 0 || totalSpent.coal() < 0 || totalSpent.food() < 0) {
            throw new IllegalArgumentException("totalSpent cannot be negative");
        }
        return totalSpent.scaled(config.economyRules().scrapRefundFraction());
    }

    /**
     * Cost of the next level of an upgrade: {@code costFractionOfSpent} of everything already
     * spent on that building/gun, paid in the same resource as construction.
     */
    public long upgradeCost(GameConfig.UpgradeSpec upgrade, long totalSpentOnTarget, int currentLevel) {
        if (currentLevel < 0) {
            throw new IllegalArgumentException("currentLevel must be >= 0, was " + currentLevel);
        }
        if (currentLevel >= upgrade.maxLevels()) {
            throw new IllegalArgumentException(upgrade.name() + " is already at max level");
        }
        if (totalSpentOnTarget < 0) {
            throw new IllegalArgumentException("totalSpentOnTarget must be >= 0, was " + totalSpentOnTarget);
        }
        return (long) Math.floor(totalSpentOnTarget * upgrade.costFractionOfSpent());
    }
}
