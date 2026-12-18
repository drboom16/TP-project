package com.blitzdefence.web;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.repository.GameSessionRepository;
import com.blitzdefence.web.dto.AdvanceGameRequest;
import com.blitzdefence.web.dto.NewGameRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST controller for creating, retrieving, advancing and listing saved game sessions. */
@RestController
@RequestMapping("/api/sessions")
public class GameSessionController {

    private final GameSessionRepository repository;
    private final GameConfig config;

    public GameSessionController(GameSessionRepository repository, GameConfig config) {
        this.repository = repository;
        this.config = config;
    }

    /** DONE — create a new in-progress game at wave 1 with the configured starting stock. */
    @PostMapping
    public GameSession startGame(@Valid @RequestBody NewGameRequest request) {
        GameConfig.Resources stock = config.startingStock();
        GameSession session =
                new GameSession(
                        request.playerName(),
                        1,
                        config.baseHp(),
                        stock.gold(),
                        stock.steel(),
                        stock.coal(),
                        stock.food(),
                        GameStatus.IN_PROGRESS);
        return repository.save(session);
    }

    /** DONE — fetch one game, or 404 if it does not exist. */
    @GetMapping("/{id}")
    public ResponseEntity<GameSession> getGame(@PathVariable Long id) {
        return repository
                .findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Advances a game and persists its updated state.
     *
     * @param id the ID of the game session to advance
     * @param request the updated game state after the wave
     * @return 200 OK with the updated session, 404 Not Found if the session does not exist, or 409
     *     Conflict if the game is lost, the reported wave is stale, or a concurrent update wins
     */
    @PatchMapping("/{id}/advance")
    public ResponseEntity<GameSession> advanceGame(
            @PathVariable @NonNull Long id, @Valid @RequestBody AdvanceGameRequest request) {
        return repository
                .findById(id)
                .map(session -> {
                    long expectedWave = session.getCurrentWave();
                    if (session.getStatus() == GameStatus.WON) {
                        expectedWave++;
                    }
                    if (session.getStatus() == GameStatus.LOST
                            || request.currentWave() != expectedWave) {
                        return ResponseEntity.status(HttpStatus.CONFLICT).<GameSession>build();
                    }

                    session.advance(
                            request.baseHP(),
                            request.gold(),
                            request.steel(),
                            request.coal(),
                            request.food(),
                            config.waves().size());

                    try {
                        return ResponseEntity.ok(repository.saveAndFlush(session));
                    } catch (OptimisticLockingFailureException ex) {
                        return ResponseEntity.status(HttpStatus.CONFLICT).<GameSession>build();
                    }
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Retrieves saved game sessions, optionally filtered by game status.
     *
     * @param status the game status to filter by, or null to retrieve all sessions
     * @return 200 OK with the matching game sessions
     */
    @GetMapping
    public ResponseEntity<List<GameSession>> getSessions(
            @RequestParam(required = false) GameStatus status) {
        if (status == null) {
            return ResponseEntity.ok(repository.findAll());
        }

        return ResponseEntity.ok(repository.findByStatus(status));
    }
}
