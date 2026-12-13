package com.blitzdefence.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DONE — a full-context web test. Because it boots the whole app it also acts as a smoke test:
 * if the application context fails to start (e.g. a broken entity), this test fails.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void configExposesEverySpecNumber() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseHp").value(100))
                .andExpect(jsonPath("$.defenceLines.count").value(5))
                .andExpect(jsonPath("$.defenceLines.gunSlotsPerLine").value(4))
                .andExpect(jsonPath("$.startingStock.gold").value(1000))
                .andExpect(jsonPath("$.startingStock.steel").value(2000))
                .andExpect(jsonPath("$.bombers.length()").value(3))
                .andExpect(jsonPath("$.guns.length()").value(3))
                .andExpect(jsonPath("$.buildings.length()").value(4))
                .andExpect(jsonPath("$.waves.length()").value(10));
    }

    @Test
    void waveEndpointReturnsScriptedWave() throws Exception {
        mockMvc.perform(get("/api/waves/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waveNumber").value(1))
                .andExpect(jsonPath("$.light").value(4))
                .andExpect(jsonPath("$.endless").value(false));
    }
}
