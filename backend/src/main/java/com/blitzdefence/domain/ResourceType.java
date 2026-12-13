package com.blitzdefence.domain;

/**
 * The four resources tracked by the economy.
 *
 * <p>DONE — shared across the config and the economy code so there is only one spelling of
 * each resource in the codebase.</p>
 */
public enum ResourceType {
    GOLD,
    STEEL,
    COAL,
    FOOD
}
