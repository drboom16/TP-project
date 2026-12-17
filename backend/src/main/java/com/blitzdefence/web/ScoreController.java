package com.blitzdefence.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.ScoreEntry;
import com.blitzdefence.repository.ScoreEntryRepository;
import com.blitzdefence.web.dto.RecordScoreRequest;

import jakarta.validation.Valid;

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

    private final ScoreEntryRepository repository;

    public ScoreController(ScoreEntryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<ScoreEntry>> leaderboard() {
        return ResponseEntity.ok(repository.findTop10ByOrderByWaveReachedDesc());
    }

    @PostMapping
    public ResponseEntity<ScoreEntry> recordScore(@Valid @RequestBody RecordScoreRequest request) {
        ScoreEntry entry = new ScoreEntry(
                request.playerName(),
                request.waveReached(),
                request.finalStatus());

        ScoreEntry saved = repository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
