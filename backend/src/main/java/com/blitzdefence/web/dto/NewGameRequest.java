package com.blitzdefence.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DONE — request body for starting a new game. {@code @NotBlank}/{@code @Size} are bean
 * validation constraints; they are enforced because the controller method is annotated
 * {@code @Valid}. Copy this pattern for any request DTOs you add.
 */
public record NewGameRequest(
        @NotBlank @Size(max = 40) String playerName
) {
}
