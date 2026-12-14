package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;
import org.springframework.stereotype.Service;

/**
 * Resolves a single gun firing on a single bomber until the bomber is destroyed.
 *
 * <p>DONE — the clearest possible example of the enemy↔defense <b>interaction</b> driving two
 * runtime entities against each other while respecting the reload timer. It is deterministic,
 * so it is easy to unit-test and to expose over REST ({@code POST /api/combat/duel}).</p>
 *
 * <p>The frontend leads (Lead 1) can grow this from a "duel" into a full wave: many bombers
 * moving down the corridor, {@link Gun#pickTarget} choosing the furthest-along target each
 * tick, bombs hitting the front line, and kill/line-destroyed/base-destroyed events.</p>
 */
@Service
public class DuelService {

    private final GameConfig config;

    public DuelService(GameConfig config) {
        this.config = config;
    }

    /** Run gun {@code gunId} against bomber {@code bomberId}, both looked up in the config. */
    public DuelResult duel(String gunId, String bomberId) {
        // Place the gun and the bomber at the same tile so the bomber is always in range: this
        // duel measures pure "shots and time to kill", independent of movement.
        Gun gun = new Gun(findGun(gunId), 0.0);
        Bomber bomber = new Bomber(findBomber(bomberId));

        int shots = 0;
        double elapsedSeconds = 0.0;

        while (!bomber.isDestroyed()) {
            if (gun.isReady()) {
                gun.fireAt(bomber);
                shots++;
            } else {
                // Fast-forward exactly to the moment the gun is ready again.
                double wait = gun.cooldownRemaining();
                gun.tick(wait);
                elapsedSeconds += wait;
            }
        }

        return new DuelResult(gunId, bomberId, shots, elapsedSeconds, true);
    }

    private GameConfig.GunSpec findGun(String gunId) {
        return config.guns().stream()
                .filter(g -> g.id().equals(gunId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown gun id: " + gunId));
    }

    private GameConfig.BomberSpec findBomber(String bomberId) {
        return config.bombers().stream()
                .filter(b -> b.id().equals(bomberId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown bomber id: " + bomberId));
    }
}
