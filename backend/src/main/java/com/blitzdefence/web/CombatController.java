package com.blitzdefence.web;

import com.blitzdefence.combat.DuelResult;
import com.blitzdefence.combat.DuelService;
import com.blitzdefence.web.dto.DuelRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes the combat interaction over REST.
 *
 * <p>DONE — a complete controller showing the full round trip: a validated request DTO, a
 * service call, a typed JSON response, and an exception handler that turns a bad id into a
 * 400 instead of a 500. Copy this shape for the endpoints you still have to write.</p>
 */
@RestController
@RequestMapping("/api/combat")
public class CombatController {

    private final DuelService duelService;

    public CombatController(DuelService duelService) {
        this.duelService = duelService;
    }

    /** Resolve a single gun vs a single bomber, e.g. {@code {"gunId":"standard","bomberId":"light"}}. */
    @PostMapping("/duel")
    public DuelResult duel(@Valid @RequestBody DuelRequest request) {
        return duelService.duel(request.gunId(), request.bomberId());
    }

    /** Unknown gun/bomber ids come back as 400 Bad Request with a helpful message. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadId(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
