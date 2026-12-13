package com.blitzdefence.wave;

import java.util.List;

/**
 * A single wave the client should spawn.
 *
 * <p>DONE — {@code typeSequence} is the flat spawn order of bomber ids (e.g.
 * {@code ["light","light","standard",...]}); the client decides spacing/positions.</p>
 *
 * @param waveNumber 1-based wave index
 * @param light      number of light bombers
 * @param standard   number of standard bombers
 * @param heavy      number of heavy bombers
 * @param totalPower summed power of the wave
 * @param endless    true for generated waves (11+), false for scripted waves (1–10)
 * @param typeSequence flat list of bomber ids in spawn order
 */
public record Wave(
        int waveNumber,
        int light,
        int standard,
        int heavy,
        int totalPower,
        boolean endless,
        List<String> typeSequence
) {
    public int bomberCount() {
        return light + standard + heavy;
    }
}
