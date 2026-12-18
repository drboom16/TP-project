package com.blitzdefence.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Tests concurrent updates to persisted game sessions. */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class GameSessionConcurrencyTest {
    @Autowired private GameSessionRepository repository;

    @Test
    void staleUpdateCannotOverwriteLoss() {
        GameSession initial = repository.saveAndFlush(
                new GameSession("Player1", 3, 100, 100, 80, 60, 100, GameStatus.IN_PROGRESS));
        GameSession losing = repository.findById(initial.getId()).orElseThrow();
        GameSession stale = repository.findById(initial.getId()).orElseThrow();

        losing.advance(0, 150, 100, 50, 75, 10);
        repository.saveAndFlush(losing);
        stale.advance(80, 150, 100, 50, 75, 10);
        assertThrows(OptimisticLockingFailureException.class, () -> repository.saveAndFlush(stale));

        GameSession saved = repository.findById(initial.getId()).orElseThrow();
        assertEquals(GameStatus.LOST, saved.getStatus());
        assertEquals(0, saved.getBaseHp());
        assertEquals(3, saved.getCurrentWave());
    }
}
