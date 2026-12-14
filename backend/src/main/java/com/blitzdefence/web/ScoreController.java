package com.blitzdefence.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Leaderboard endpoints.
 *
 * <p>TODO(trainee 2 — persistence & API) — implement once {@code ScoreEntry} + {@code ScoreEntryRepository}
 * are real. Inject the repository (constructor injection, like {@link ConfigController} and
 * {@link GameSessionController}), then:</p>
 * <ul>
 *   <li>{@code GET /api/scores} → return the top scores;</li>
 *   <li>{@code POST /api/scores} → record a finished game (validate the body with a DTO +
 *       {@code @Valid}, like {@code NewGameRequest}).</li>
 * </ul>
 *
 * <p>Both endpoints return 501 Not Implemented until you build them — but the app boots and
 * every other endpoint works.</p>
 */
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    @GetMapping
    public ResponseEntity<Void> leaderboard() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @PostMapping
    public ResponseEntity<Void> recordScore() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
