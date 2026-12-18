package com.blitzdefence.web.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Represents a request to advance a game session with the updated base health and resource balances
 * after a wave.
 *
 * @param baseHP the remaining base health
 * @param gold the updated gold balance
 * @param steel the updated steel balance
 * @param coal the updated coal balance
 * @param food the updated food balance
 * @param currentWave the wave whose result is being saved; for a won session this is the next
 *     endless wave after the last saved wave
 */
public record AdvanceGameRequest(
        @JsonProperty("baseHp") @JsonAlias("baseHP") @NotNull @Min(0) Integer baseHP,
        @NotNull @Min(0) Long gold,
        @NotNull @Min(0) Long steel,
        @NotNull @Min(0) Long coal,
        @NotNull @Min(0) Long food,
        @NotNull @Min(0) Integer currentWave) {}
