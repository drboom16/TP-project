package com.blitzdefence.repository;

import com.blitzdefence.domain.ScoreEntry;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * A leaderboard repository that stores all ScoreEntries. Provides persistence and retrieval
 * operations for leaderboard entries.
 */
public interface ScoreEntryRepository extends JpaRepository<ScoreEntry, Long> {

    /**
     * Retrieves up to ten leaderboard entries in descending order of wave reached.
     *
     * @return the ten highest-ranked entries, or fewer if insufficient entries exist
     */
    List<ScoreEntry> findTop10ByOrderByWaveReachedDesc();
}
