package com.blitzdefence.wave;

import com.blitzdefence.config.GameConfig;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Produces the bomber composition for any wave number.
 *
 * <p>DONE — this is a complete, tested example of the "waves" task:</p>
 * <ul>
 *   <li>waves 1–10 are read straight from {@link GameConfig};</li>
 *   <li>from wave 11 ("endless") the total power rises 10% per wave, rounded up, and bomber
 *       types are picked at random until the power budget is spent.</li>
 * </ul>
 *
 * <p>Generation is seeded by the wave number so a given wave is reproducible (handy for
 * players and for tests). {@link #generate(int, Random)} lets tests inject their own RNG.</p>
 */
@Service
public class WaveService {

    private final GameConfig config;

    public WaveService(GameConfig config) {
        this.config = config;
    }

    /** The wave for the given 1-based wave number. */
    public Wave waveFor(int waveNumber) {
        if (waveNumber < 1) {
            throw new IllegalArgumentException("waveNumber must be >= 1, was " + waveNumber);
        }

        List<GameConfig.WaveSpec> scripted = config.waves();
        if (waveNumber <= scripted.size()) {
            GameConfig.WaveSpec spec = scripted.get(waveNumber - 1);
            return new Wave(
                    spec.wave(), spec.light(), spec.standard(), spec.heavy(), spec.totalPower(),
                    false, spawnOrder(spec.light(), spec.standard(), spec.heavy()));
        }

        // Endless: deterministic per wave number.
        return generate(waveNumber, new Random(waveNumber * 2654435761L));
    }

    /** The total power budget for a wave number, applying endless scaling from wave 11. */
    public int totalPowerFor(int waveNumber) {
        List<GameConfig.WaveSpec> scripted = config.waves();
        if (waveNumber <= scripted.size()) {
            return scripted.get(waveNumber - 1).totalPower();
        }
        int power = scripted.get(scripted.size() - 1).totalPower(); // wave 10 power
        double growth = config.endlessScaling().powerGrowthPerWave();
        for (int w = scripted.size() + 1; w <= waveNumber; w++) {
            power = (int) Math.ceil(power * (1.0 + growth));
        }
        return power;
    }

    /**
     * Generate an endless wave for a given power budget using the supplied RNG.
     * Visible for testing so the randomness can be controlled.
     */
    Wave generate(int waveNumber, Random rng) {
        int budget = totalPowerFor(waveNumber);
        int light = 0, standard = 0, heavy = 0;
        int remaining = budget;

        // Powers available, cheapest first so "light" (power 1) is always a valid fallback.
        int pLight = GameConfig.POWER_LIGHT;
        int pStandard = GameConfig.POWER_STANDARD;
        int pHeavy = GameConfig.POWER_HEAVY;

        while (remaining > 0) {
            // Which types still fit in the remaining budget?
            List<String> affordable = new ArrayList<>(3);
            if (pHeavy <= remaining) affordable.add("heavy");
            if (pStandard <= remaining) affordable.add("standard");
            if (pLight <= remaining) affordable.add("light");

            String pick = affordable.get(rng.nextInt(affordable.size()));
            switch (pick) {
                case "heavy" -> { heavy++; remaining -= pHeavy; }
                case "standard" -> { standard++; remaining -= pStandard; }
                default -> { light++; remaining -= pLight; }
            }
        }

        return new Wave(waveNumber, light, standard, heavy, budget, true,
                spawnOrder(light, standard, heavy));
    }

    /** Flatten the counts into a spawn sequence (heavies first, then standard, then light). */
    private List<String> spawnOrder(int light, int standard, int heavy) {
        List<String> order = new ArrayList<>(light + standard + heavy);
        for (int i = 0; i < heavy; i++) order.add("heavy");
        for (int i = 0; i < standard; i++) order.add("standard");
        for (int i = 0; i < light; i++) order.add("light");
        return order;
    }
}
