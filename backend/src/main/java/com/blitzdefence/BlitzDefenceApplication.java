package com.blitzdefence;

import com.blitzdefence.config.GameConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Entry point for the Blitz Defence backend.
 *
 * <p>DONE — this is wired up for you. The one thing worth noticing is the {@link GameConfig}
 * bean below: it is the single source of truth for every number in the spec, and it is
 * injected into services and controllers that need the rules.</p>
 */
@SpringBootApplication
public class BlitzDefenceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlitzDefenceApplication.class, args);
    }

    /**
     * Expose the game rules as a Spring bean so any service/controller can inject it.
     */
    @Bean
    public GameConfig gameConfig() {
        return GameConfig.defaults();
    }
}
