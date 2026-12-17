package com.blitzdefence.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

/**
 * A persisted game in progress (or finished).
 *
 * <p>DONE — a complete JPA entity to copy the pattern from. Note:</p>
 * <ul>
 *   <li>{@code @Entity} + {@code @Id} + {@code @GeneratedValue} make it a table row;</li>
 *   <li>JPA needs the no-args constructor — keep it;</li>
 *   <li>{@code @PrePersist}/{@code @PreUpdate} stamp the timestamps automatically.</li>
 * </ul>
 *
 * <p>The {@code ScoreEntry} entity is left for you to write using this as a model — see
 * {@code docs/TRAINEE_TASKS.md}.</p>
 */
@Entity
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String playerName;

    private int currentWave;
    private int baseHp;

    // The four resource balances, flattened into columns.
    private long gold;
    private long steel;
    private long coal;
    private long food;

    @Enumerated(EnumType.STRING)
    private GameStatus status;

    private Instant createdAt;
    private Instant updatedAt;

    /** Required by JPA. */
    protected GameSession() {
    }

    public GameSession(String playerName, int currentWave, int baseHp,
                       long gold, long steel, long coal, long food, GameStatus status) {
        this.playerName = playerName;
        this.currentWave = currentWave;
        this.baseHp = baseHp;
        this.gold = gold;
        this.steel = steel;
        this.coal = coal;
        this.food = food;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public int getCurrentWave() { return currentWave; }
    public void setCurrentWave(int currentWave) { this.currentWave = currentWave; }

    public int getBaseHp() { return baseHp; }
    public void setBaseHp(int baseHp) { this.baseHp = baseHp; }

    public long getGold() { return gold; }
    public void setGold(long gold) { this.gold = gold; }

    public long getSteel() { return steel; }
    public void setSteel(long steel) { this.steel = steel; }

    public long getCoal() { return coal; }
    public void setCoal(long coal) { this.coal = coal; }

    public long getFood() { return food; }
    public void setFood(long food) { this.food = food; }

    public GameStatus getStatus() { return status; }
    public void setStatus(GameStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
    
    // OPT: advance function used purely to update game stats
    public void advance(int baseHp, long gold, long steel, long coal, long food) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Game has already finished");
        }

        this.baseHp = baseHp;
        this.gold = gold;
        this.steel = steel;
        this.coal = coal;
        this.food = food;

        if (this.baseHp == 0) {
            status = GameStatus.LOST;
        } else if (currentWave == 10) {
            status = GameStatus.WON;
        } else {
            currentWave++;
        }
    }
}
