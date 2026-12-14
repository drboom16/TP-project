package com.blitzdefence.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DONE — example web test for the combat endpoint, covering the happy path, validation and the
 * bad-id branch.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CombatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void duelReturnsTheOutcome() throws Exception {
        mockMvc.perform(post("/api/combat/duel")
                        .contentType("application/json")
                        .content("{\"gunId\":\"standard\",\"bomberId\":\"light\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shotsToDestroy").value(2))
                .andExpect(jsonPath("$.secondsToDestroy").value(3.0))
                .andExpect(jsonPath("$.destroyed").value(true));
    }

    @Test
    void blankIdsFailValidationWith400() throws Exception {
        mockMvc.perform(post("/api/combat/duel")
                        .contentType("application/json")
                        .content("{\"gunId\":\"\",\"bomberId\":\"light\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdReturns400() throws Exception {
        mockMvc.perform(post("/api/combat/duel")
                        .contentType("application/json")
                        .content("{\"gunId\":\"railgun\",\"bomberId\":\"light\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
