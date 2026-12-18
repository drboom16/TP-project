package com.blitzdefence.web.dto;

import com.blitzdefence.domain.GameStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Represents a request to record a finished game's leaderboard entry.
 *
 * @param playerName the player's display name
 * @param waveReached the wave reached before the game ended
 * @param finalStatus the game's terminal status
 */
public record RecordScoreRequest(
        @NotBlank @Size(max = 40) String playerName,
        @NotNull @Min(0) Integer waveReached,
        @NotNull GameStatus finalStatus) {

    /**
     * Validates that the game status is terminal. Null values are handled separately by the {@code
     * NotNull} constraint.
     *
     * @return true if the status is WON, LOST or null; false otherwise
     */
    @AssertTrue(message = "Final game status must be either WON or LOST")
    public boolean isValidFinalStatus() {
        return finalStatus == null
                || finalStatus == GameStatus.LOST
                || finalStatus == GameStatus.WON;
    }
}
