package com.blitzdefence.economy;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class BuildingStore {
    private final Map<Long, List<PlacedBuilding>> bySession = new ConcurrentHashMap<>();

    public List<PlacedBuilding> get(Long sessionId) {
        return bySession.computeIfAbsent(sessionId, id -> new ArrayList<>());
    }

    


}