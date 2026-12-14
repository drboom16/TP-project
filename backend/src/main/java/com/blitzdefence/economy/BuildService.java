package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import org.springframework.stereotype.Service;

/**
 * Construction, upgrades, selling and repair costs.
 *
 * <p>MIXED — {@link #repairCost(int)} is DONE as a worked example of reading numbers from the
 * config. The rest are TODO(trainee 1 — economy). Keep all cost maths here and unit-test it.</p>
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
        // TODO(trainee): return totalSpent scaled by the scrap refund fraction.
        throw new UnsupportedOperationException("BuildService.sellRefund not implemented yet");
    }

    /**
     * Cost of the next level of an upgrade: {@code costFractionOfSpent} of everything already
     * spent on that building/gun, paid in the same resource as construction.
     */
    public long upgradeCost(GameConfig.UpgradeSpec upgrade, long totalSpentOnTarget, int currentLevel) {
        // TODO(trainee): reject if currentLevel >= upgrade.maxLevels(); otherwise return
        //   totalSpentOnTarget * upgrade.costFractionOfSpent(), floored.
        throw new UnsupportedOperationException("BuildService.upgradeCost not implemented yet");
    }
}
