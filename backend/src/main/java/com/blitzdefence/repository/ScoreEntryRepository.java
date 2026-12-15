package com.blitzdefence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.blitzdefence.domain.ScoreEntry;

/**
 * Leaderboard repository.
 *
 * <p>TODO(trainee 2 — persistence & API) — once {@code ScoreEntry} is a JPA {@code @Entity}, make this extend
 * {@code JpaRepository<ScoreEntry, Long>} and add a derived query for the top scores, e.g.:</p>
 *
 * <pre>{@code
 * public interface ScoreEntryRepository extends JpaRepository<ScoreEntry, Long> {
 *     List<ScoreEntry> findTop10ByOrderByWaveReachedDesc();
 * }
 * }</pre>
 *
 * <p>It is left as an empty, non-Spring-Data interface for now so the application still boots
 * (Spring Data would fail to build a repository for a type that is not yet an entity).</p>
 * 
 * <p>TODO: replace comment with concise documentation. Will do this once all the code 
 * implementation is done.</p>
 * 
 * <p>Could also include more queries later on if time permits (or if necessary)</p>
 */

public interface ScoreEntryRepository extends JpaRepository<ScoreEntry, Long> {

    List<ScoreEntry> findTop10ByOrderByWaveReachedDesc();
}
