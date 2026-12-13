package com.blitzdefence.web;

import com.blitzdefence.config.GameConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the single source-of-truth {@link GameConfig} to the frontend.
 *
 * <p>DONE — a complete, minimal controller. Use it as the template for the controllers you
 * still need to write (see {@code docs/TRAINEE_TASKS.md}).</p>
 */
@RestController
@RequestMapping("/api")
public class ConfigController {

    private final GameConfig gameConfig;

    public ConfigController(GameConfig gameConfig) {
        this.gameConfig = gameConfig;
    }

    /** Return every rule/number the client needs to render and simulate the game. */
    @GetMapping("/config")
    public GameConfig getConfig() {
        return gameConfig;
    }
}
