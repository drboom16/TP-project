package com.blitzdefence.domain;

import java.time.Instant;

import jakarta.persistence.*;

/**
 * A finished game's leaderboard entry.
 *
 * <p>TODO(trainee 2 — persistence & API) — turn this into a JPA {@code @Entity}, using {@link GameSession} as
 * the model:</p>
 * <ul>
 *   <li>annotate the class {@code @Entity};</li>
 *   <li>add a generated {@code Long id} with {@code @Id} + {@code @GeneratedValue};</li>
 *   <li>keep the no-args constructor JPA needs;</li>
 *   <li>add a {@code recordedAt} timestamp via {@code @PrePersist} if you like.</li>
 * </ul>
 *
 * <p>It is deliberately a plain class for now so the application still boots — Hibernate will
 * reject an {@code @Entity} that has no {@code @Id}. Once it is a real entity, wire up
 * {@code ScoreEntryRepository} and {@code ScoreController}.</p>
 * 
 * <p>TODO: Replace above instructions with concise documentation. Will do this once all the code implementations 
 * are done.</p>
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

    protected ScoreEntry() {
    }

    public ScoreEntry(String playerName, int waveReached, GameStatus finalStatus) {
        this.playerName = playerName;
        this.waveReached = waveReached;
        this.finalStatus = finalStatus;
    }

    @PrePersist
    void onCreate() {
        this.recordedAt = Instant.now();
    }

    public Long getId() { return id; }
    
    public String getPlayerName() { return playerName; }
    
    public int getWaveReached() { return waveReached; }
    
    public GameStatus getFinalStatus() { return finalStatus; }
    
    public Instant getRecordedAt() { return recordedAt; }
}
