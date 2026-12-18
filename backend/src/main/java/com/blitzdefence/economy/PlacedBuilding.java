package com.blitzdefence.economy;

/**
 * A building the player has constructed on a plot.
 *
 * <p>DONE — a simple state holder for the economy code to work with. {@code totalGoldSpent}
 * accumulates construction + upgrade spend so that sell refunds (50%) and the next upgrade
 * cost (a fraction of total spent) can be computed.</p>
 */
public record PlacedBuilding(
        String buildingId,
        int plantEfficiencyLevel,
        long totalGoldSpent,
        Produceable theBuilding,
        long session
) {
}
