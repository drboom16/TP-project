package com.blitzdefence.repository;

import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * DONE — a Spring Data repository. You get CRUD (save/findById/findAll/delete…) for free just
 * by extending {@link JpaRepository}. The method below is a derived query: Spring implements
 * it from the method name. Copy this pattern for {@code ScoreEntryRepository}.
 */
public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    List<GameSession> findByStatus(GameStatus status);
}
