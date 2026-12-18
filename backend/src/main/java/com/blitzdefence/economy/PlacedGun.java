package com.blitzdefence.economy;

/**
 * A gun installed in a defence-line slot.
 *
 * <p>DONE — a simple state holder. {@code totalSteelSpent} accumulates construction + upgrade
 * spend (guns are built/upgraded in steel) for refunds and upgrade-cost maths.</p>
 */
public record PlacedGun(
        String gunId,
        int crewTrainingLevel,
        int improvedMunitionsLevel,
        long totalSteelSpent
        
) {
}
