package com.blitzdefence.combat;

/**
 * Outcome of a single gun-vs-bomber duel.
 *
 * <p>DONE — a simple immutable result DTO. {@code secondsToDestroy} is driven purely by the
 * gun's reload time (the first shot lands at t=0).</p>
 */
public record DuelResult(
        String gunId,
        String bomberId,
        int shotsToDestroy,
        double secondsToDestroy,
        boolean destroyed
) {
}
