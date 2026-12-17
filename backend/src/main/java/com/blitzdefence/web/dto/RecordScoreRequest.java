package com.blitzdefence.web.dto;

import com.blitzdefence.domain.GameStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordScoreRequest(
    @NotBlank @Size(max = 40) String playerName,
    @Min(0) int waveReached,
    @NotNull GameStatus finalStatus
) {
    @AssertTrue(message = "Final game status must be either WON or LOST")
    public boolean isValidFinalStatus() {
        return finalStatus == null || finalStatus == GameStatus.LOST || finalStatus == GameStatus.WON;
    }
}
