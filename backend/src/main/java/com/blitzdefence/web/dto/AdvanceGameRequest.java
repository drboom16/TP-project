package com.blitzdefence.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AdvanceGameRequest(
    @NotNull @Min(0) Integer baseHP,
    @NotNull @Min(0) Long gold,
    @NotNull @Min(0) Long steel,
    @NotNull @Min(0) Long coal,
    @NotNull @Min(0) Long food,
    @NotNull @Min(0) Integer currentWave
) {
}
