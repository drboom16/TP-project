package com.blitzdefence.wave;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * DONE — exposes wave generation. {@code GET /api/waves/{n}} returns the composition for any
 * wave, scripted or endless.
 */
@RestController
@RequestMapping("/api/waves")
public class WaveController {

    private final WaveService waveService;

    public WaveController(WaveService waveService) {
        this.waveService = waveService;
    }

    @GetMapping("/{waveNumber}")
    @PutMapping("/{resource}")
    public Wave getWave(@PathVariable int waveNumber) {
        return waveService.waveFor(waveNumber);
    }
}
