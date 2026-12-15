package com.blitzdefence.repository;

import java.util.List;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.domain.ScoreEntry;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ScoreEntryRepositoryTest {

    @Autowired
    private ScoreEntryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testSaveAndRetrieveScoreEntry() {
        ScoreEntry entry = new ScoreEntry(
            "Player1", 15, GameStatus.LOST
        );

        ScoreEntry saved = repository.saveAndFlush(entry);

        assertNotNull(saved.getId());

        entityManager.clear();

        ScoreEntry retrieved = repository.findById(saved.getId())
            .orElseThrow();

        assertEquals(saved.getId(), retrieved.getId());
        assertEquals("Player1", retrieved.getPlayerName());
        assertEquals(15, retrieved.getWaveReached());
        assertEquals(GameStatus.LOST, retrieved.getFinalStatus());
    }

    @Test
    void testGeneratedIdsAreUnique() {
        ScoreEntry first = repository.saveAndFlush(
            new ScoreEntry("Player1", 10, GameStatus.LOST)
        );

        ScoreEntry second = repository.saveAndFlush(
            new ScoreEntry("Player2", 15, GameStatus.LOST)
        );

        assertNotNull(first.getId());
        assertNotNull(second.getId());
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void testRecordedAtIsGenerated() {
        ScoreEntry entry = new ScoreEntry(
            "Player1", 10, GameStatus.LOST
        );

        assertNull(entry.getRecordedAt());

        ScoreEntry saved = repository.saveAndFlush(entry);

        assertNotNull(saved.getRecordedAt());

        entityManager.clear();

        ScoreEntry retrieved = repository.findById(saved.getId())
            .orElseThrow();

        assertNotNull(retrieved.getRecordedAt());
    }

    @Test
    void testLeaderboardOrdering() {
        repository.saveAllAndFlush(List.of(
            new ScoreEntry("Player1", 5, GameStatus.LOST),
            new ScoreEntry("Player2", 20, GameStatus.LOST),
            new ScoreEntry("Player3", 10, GameStatus.LOST)
        ));

        entityManager.clear();

        List<ScoreEntry> scores =
            repository.findTop10ByOrderByWaveReachedDesc();

        assertEquals(3, scores.size());
        assertEquals(20, scores.get(0).getWaveReached());
        assertEquals(10, scores.get(1).getWaveReached());
        assertEquals(5, scores.get(2).getWaveReached());
    }

    @Test
    void testLeaderboardLimit() {
        for (int i = 1; i <= 15; i++) {
            repository.save(
                new ScoreEntry("Player" + i, i, GameStatus.LOST)
            );
        }

        repository.flush();
        entityManager.clear();

        List<ScoreEntry> scores =
            repository.findTop10ByOrderByWaveReachedDesc();

        assertEquals(10, scores.size());

        for (int i = 0; i < 10; i++) {
            assertEquals(15 - i, scores.get(i).getWaveReached());
        }
    }

    @Test
    void testEmptyLeaderboard() {
        List<ScoreEntry> scores =
            repository.findTop10ByOrderByWaveReachedDesc();

        assertTrue(scores.isEmpty());
    }

    @Test
    void testLeaderboardWithIdenticalScores() {
        repository.saveAllAndFlush(List.of(
            new ScoreEntry("Player1", 10, GameStatus.LOST),
            new ScoreEntry("Player2", 20, GameStatus.LOST),
            new ScoreEntry("Player3", 20, GameStatus.LOST),
            new ScoreEntry("Player4", 5, GameStatus.LOST)
        ));

        entityManager.clear();

        List<ScoreEntry> scores =
            repository.findTop10ByOrderByWaveReachedDesc();

        assertEquals(4, scores.size());
        assertEquals(20, scores.get(0).getWaveReached());
        assertEquals(20, scores.get(1).getWaveReached());
        assertEquals(10, scores.get(2).getWaveReached());
        assertEquals(5, scores.get(3).getWaveReached());

        assertNotEquals(scores.get(0).getId(), scores.get(1).getId());
    }
}
