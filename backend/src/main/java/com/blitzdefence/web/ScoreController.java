package com.blitzdefence.web;

import com.blitzdefence.domain.ScoreEntry;
import com.blitzdefence.repository.ScoreEntryRepository;
import com.blitzdefence.web.dto.RecordScoreRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for retrieving leaderboard entries and recording the results of finished games.
 */
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreEntryRepository repository;

    public ScoreController(ScoreEntryRepository repository) {
        this.repository = repository;
    }

    /**
     * Retrieves the ten highest-ranked leaderboard entries.
     *
     * @return 200 OK with up to ten entries ordered by wave reached
     */
    @GetMapping
    public ResponseEntity<List<ScoreEntry>> leaderboard() {
        return ResponseEntity.ok(repository.findTop10ByOrderByWaveReachedDesc());
    }

    /**
     * Records a finished game's result on the leaderboard.
     *
     * @param request the validated game result to record
     * @return 201 Created with the persisted leaderboard entry
     */
    @PostMapping
    public ResponseEntity<ScoreEntry> recordScore(@Valid @RequestBody RecordScoreRequest request) {
        ScoreEntry entry =
                new ScoreEntry(request.playerName(), request.waveReached(), request.finalStatus());

        ScoreEntry saved = repository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
