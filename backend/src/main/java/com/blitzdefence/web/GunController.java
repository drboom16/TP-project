package com.blitzdefence.web;

import com.blitzdefence.economy.GunPlacement;
import com.blitzdefence.economy.GunService;
import com.blitzdefence.web.dto.PlaceGunRequest;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** REST endpoints for placing, listing and selling the guns in a game session. */
@RestController
@RequestMapping("/api/sessions/{sessionId}/guns")
public class GunController {

    private final GunService gunService;

    public GunController(GunService gunService) {
        this.gunService = gunService;
    }

    @GetMapping
    public List<GunPlacement> listGuns(@PathVariable long sessionId) {
        return gunService.list(sessionId);
    }

    /** Place a gun on a free tile, paying its steel cost. Returns the gun and updated session. */
    @PostMapping
    public ResponseEntity<GunService.Result> placeGun(
            @PathVariable long sessionId, @Valid @RequestBody PlaceGunRequest request) {
        GunService.Result result =
                gunService.place(sessionId, request.col(), request.row(), request.gunId());
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    /** Sell the gun on a tile for a partial steel refund. Returns the sold gun and updated session. */
    @DeleteMapping("/{col}/{row}")
    public GunService.Result sellGun(
            @PathVariable long sessionId, @PathVariable int col, @PathVariable int row) {
        return gunService.sell(sessionId, col, row);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, String>> handleConcurrentUpdate(
            OptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "The game session was updated by another request; retry"));
    }
}
