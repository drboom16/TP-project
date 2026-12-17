package com.blitzdefence.web;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.repository.GameSessionRepository;
import com.blitzdefence.web.dto.AdvanceGameRequest;
import com.blitzdefence.web.dto.NewGameRequest;
import jakarta.validation.Valid;

import java.util.List;

import org.apache.catalina.connector.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD-ish endpoints for saved games.
 *
 * <p>MIXED — two endpoints are DONE as worked examples; the rest are yours.</p>
 * <ul>
 *   <li>DONE: {@code POST /api/sessions} starts a new game seeded from {@link GameConfig}.</li>
 *   <li>DONE: {@code GET /api/sessions/{id}} fetches one.</li>
 *   <li>TODO(trainee): advancing a wave, listing the leaderboard, deleting a game, etc.</li>
 * </ul>
 */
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
        GameSession session = new GameSession(
                request.playerName(),
                1,
                config.baseHp(),
                stock.gold(), stock.steel(), stock.coal(), stock.food(),
                GameStatus.IN_PROGRESS);
        return repository.save(session);
    }

    /** DONE — fetch one game, or 404 if it does not exist. */
    @GetMapping("/{id}")
    public ResponseEntity<GameSession> getGame(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // TODO(trainee 2 — persistence & API): PATCH /api/sessions/{id}/advance
    //   Apply the result of a cleared wave: increment currentWave, persist the updated
    //   resource balances and baseHp, and flip status to WON when wave 10 is cleared or LOST
    //   when baseHp hits 0. Validate the request body with a DTO + @Valid, like startGame above.

    // v2: Advance logic mostly done through advance from GameSession instead
    @PatchMapping("/{id}/advance")
    public ResponseEntity<GameSession> advanceGame(@PathVariable @NonNull Long id,
        @Valid @RequestBody AdvanceGameRequest request) {
        return repository.findById(id).map(session -> {
            if (session.getStatus() != GameStatus.IN_PROGRESS) {
                return ResponseEntity.status(HttpStatus.CONFLICT).<GameSession>build();
            }

            session.advance(request.baseHP(), request.gold(), request.steel(), request.coal(), request.food());
            
            return ResponseEntity.ok(repository.save(session));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    // TODO(trainee 2 — persistence & API): GET /api/sessions  (optionally filtered by ?status=)
    //   Return a list of games. A derived query for the filter already exists on the
    //   repository: GameSessionRepository.findByStatus(...).
    @GetMapping
    public ResponseEntity<List<GameSession>> getSessions(@RequestParam(required = false) GameStatus status) {
        if (status == null) {
            return ResponseEntity.ok(repository.findAll());
        }

        return ResponseEntity.ok(repository.findByStatus(status));
    }
}
