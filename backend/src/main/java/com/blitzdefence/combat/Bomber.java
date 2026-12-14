package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;

/**
 * One enemy bomber in flight.
 *
 * <p>DONE — a worked example of a <b>runtime game entity</b>. Note it is NOT a JPA/database
 * entity (that is {@code GameSession}); it is an in-memory object that lives for the length of
 * a wave. Build the other enemy behaviours by copying this pattern.</p>
 *
 * <p>Position is 1-D: {@code progressTiles} starts at 0 at the corridor entrance and grows as
 * the bomber flies toward the base.</p>
 */
public class Bomber {

    private final String typeId;
    private final int maxHp;
    private int hp;
    private final int bombDamage;
    private final double speedTilesPerSecond;
    private double progressTiles;

    /** Build a bomber from its config spec (the normal way). */
    public Bomber(GameConfig.BomberSpec spec) {
        this(spec.id(), spec.hp(), spec.bombDamage(), spec.speedTilesPerSecond());
    }

    /** Build a bomber from explicit values (handy in tests). */
    public Bomber(String typeId, int hp, int bombDamage, double speedTilesPerSecond) {
        if (hp <= 0) {
            throw new IllegalArgumentException("hp must be > 0, was " + hp);
        }
        this.typeId = typeId;
        this.maxHp = hp;
        this.hp = hp;
        this.bombDamage = bombDamage;
        this.speedTilesPerSecond = speedTilesPerSecond;
        this.progressTiles = 0;
    }

    /** Apply incoming fire. HP never drops below 0. */
    public void takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("damage must be >= 0, was " + amount);
        }
        hp = Math.max(0, hp - amount);
    }

    public boolean isDestroyed() {
        return hp == 0;
    }

    /** Fly toward the base for the given number of seconds. */
    public void advance(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0, was " + seconds);
        }
        progressTiles += speedTilesPerSecond * seconds;
    }

    public String typeId() { return typeId; }
    public int maxHp() { return maxHp; }
    public int hp() { return hp; }
    public int bombDamage() { return bombDamage; }
    public double speedTilesPerSecond() { return speedTilesPerSecond; }
    public double progressTiles() { return progressTiles; }
}
