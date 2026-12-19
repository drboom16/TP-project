package com.blitzdefence.economy;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory store of the buildings placed in each game session, at most one per tile.
 * Contents are lost when the backend restarts.
 */
@Component
public class BuildingStore {
    private final Map<Long, List<BuildingPlacement>> bySession = new HashMap<>();

    /** A read-only copy of the session's buildings; empty if it has none. */
    public synchronized List<BuildingPlacement> list(long sessionId) {
        return List.copyOf(bySession.getOrDefault(sessionId, List.of()));
    }

    public synchronized Optional<BuildingPlacement> find(long sessionId, int col, int row) {
        return bySession.getOrDefault(sessionId, List.of()).stream()
                .filter(placement -> placement.col() == col && placement.row() == row)
                .findFirst();
    }

    /** Adds the building, or returns false (and changes nothing) if its tile is already taken. */
    public synchronized boolean add(long sessionId, BuildingPlacement placement) {
        if (find(sessionId, placement.col(), placement.row()).isPresent()) {
            return false;
        }
        bySession.computeIfAbsent(sessionId, id -> new ArrayList<>()).add(placement);
        return true;
    }

    /** Removes and returns the building on the tile, if there is one. */
    public synchronized Optional<BuildingPlacement> remove(long sessionId, int col, int row) {
        Optional<BuildingPlacement> found = find(sessionId, col, row);
        found.ifPresent(placement -> bySession.get(sessionId).remove(placement));
        return found;
    }

    public synchronized void clear(long sessionId) {
        bySession.remove(sessionId);
    }
}