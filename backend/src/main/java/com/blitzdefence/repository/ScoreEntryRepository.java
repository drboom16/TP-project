package com.blitzdefence.repository;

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
 */
public interface ScoreEntryRepository {
}
