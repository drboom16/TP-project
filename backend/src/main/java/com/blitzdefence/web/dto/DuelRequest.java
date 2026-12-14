package com.blitzdefence.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DONE — request body for {@code POST /api/combat/duel}. The ids must match entries in the
 * config (e.g. {@code "light"}, {@code "standard"}, {@code "heavy"}).
 */
public record DuelRequest(
        @NotBlank String gunId,
        @NotBlank String bomberId
) {
}
