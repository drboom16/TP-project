package com.blitzdefence.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Request body for {@code POST /api/sessions/{id}/guns}, e.g.
 * {@code {"col":4,"row":7,"gunId":"standard"}}.
 */
public record PlaceGunRequest(
        @NotNull @PositiveOrZero Integer col,
        @NotNull @PositiveOrZero Integer row,
        @NotBlank String gunId
) {
}
