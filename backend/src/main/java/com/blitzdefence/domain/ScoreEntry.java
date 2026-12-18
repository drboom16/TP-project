package com.blitzdefence.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Represents a finished game's leaderboard entry, containing the player's game name, wave reached,
 * final game status and recording timestamp.
 */
@Entity
public class ScoreEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String playerName;

    private int waveReached;

    @Enumerated(EnumType.STRING)
    private GameStatus finalStatus;

    private Instant recordedAt;

    protected ScoreEntry() {}

    /**
     * Creates a leaderboard entry for a finished game.
     *
     * @param playerName the player's display name
     * @param waveReached the wave reached before the game ended
     * @param finalStatus the game's terminal status
     */
    public ScoreEntry(String playerName, int waveReached, GameStatus finalStatus) {
        this.playerName = playerName;
        this.waveReached = waveReached;
        this.finalStatus = finalStatus;
    }

    /** Records the creation timestamp before the entry is first persisted. */
    @PrePersist
    void onCreate() {
        this.recordedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getWaveReached() {
        return waveReached;
    }

    public GameStatus getFinalStatus() {
        return finalStatus;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
