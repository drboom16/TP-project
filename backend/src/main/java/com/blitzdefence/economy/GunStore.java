package com.blitzdefence.economy;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory store of the guns placed in each game session, at most one per tile.
 * Same shape as {@link BuildingStore}. Contents are lost when the backend restarts.
 */
@Component
public class GunStore {
    private final Map<Long, List<GunPlacement>> bySession = new HashMap<>();

    /** A read-only copy of the session's guns; empty if it has none. */
    public synchronized List<GunPlacement> list(long sessionId) {
        return List.copyOf(bySession.getOrDefault(sessionId, List.of()));
    }

    public synchronized Optional<GunPlacement> find(long sessionId, int col, int row) {
        return bySession.getOrDefault(sessionId, List.of()).stream()
                .filter(placement -> placement.col() == col && placement.row() == row)
                .findFirst();
    }

    /** Adds the gun, or returns false (and changes nothing) if its tile is already taken. */
    public synchronized boolean add(long sessionId, GunPlacement placement) {
        if (find(sessionId, placement.col(), placement.row()).isPresent()) {
            return false;
        }
        bySession.computeIfAbsent(sessionId, id -> new ArrayList<>()).add(placement);
        return true;
    }

    /** Removes and returns the gun on the tile, if there is one. */
    public synchronized Optional<GunPlacement> remove(long sessionId, int col, int row) {
        Optional<GunPlacement> found = find(sessionId, col, row);
        found.ifPresent(placement -> bySession.get(sessionId).remove(placement));
        return found;
    }

    public synchronized void clear(long sessionId) {
        bySession.remove(sessionId);
    }
}
