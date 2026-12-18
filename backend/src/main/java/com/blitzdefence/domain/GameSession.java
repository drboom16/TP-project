package com.blitzdefence.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Represents a persisted, saved game session, including the player's progress, resource balances,
 * base health and game status.
 */
@Entity
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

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
    protected GameSession() {}

    public GameSession(
            String playerName,
            int currentWave,
            int baseHp,
            long gold,
            long steel,
            long coal,
            long food,
            GameStatus status) {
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

    public Long getId() {
        return id;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public int getCurrentWave() {
        return currentWave;
    }

    public void setCurrentWave(int currentWave) {
        this.currentWave = currentWave;
    }

    public int getBaseHp() {
        return baseHp;
    }

    public void setBaseHp(int baseHp) {
        this.baseHp = baseHp;
    }

    public long getGold() {
        return gold;
    }

    public void setGold(long gold) {
        this.gold = gold;
    }

    public long getSteel() {
        return steel;
    }

    public void setSteel(long steel) {
        this.steel = steel;
    }

    public long getCoal() {
        return coal;
    }

    public void setCoal(long coal) {
        this.coal = coal;
    }

    public long getFood() {
        return food;
    }

    public void setFood(long food) {
        this.food = food;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Advances the game by applying the updated base health and resource balances. Marks the game
     * as LOST if base health reaches zero, or WON if the final scripted wave is cleared.
     * For a won game, the current wave is the last completed endless wave.
     *
     * @param baseHp the remaining base health
     * @param gold the updated gold balance
     * @param steel the updated steel balance
     * @param coal the updated coal balance
     * @param food the updated food balance
     * @param finalWave the number of the final scripted wave
     */
    public void advance(int baseHp, long gold, long steel, long coal, long food, int finalWave) {
        if (status == GameStatus.LOST) {
            throw new IllegalStateException("Game has already finished");
        }

        boolean continuing = status == GameStatus.WON;
        this.baseHp = baseHp;
        this.gold = gold;
        this.steel = steel;
        this.coal = coal;
        this.food = food;

        if (continuing) {
            currentWave++;
        }
        if (this.baseHp == 0) {
            status = GameStatus.LOST;
        } else if (!continuing && currentWave == finalWave) {
            status = GameStatus.WON;
        } else if (!continuing) {
            currentWave++;
        }
    }
}
