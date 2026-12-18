package com.blitzdefence.web;

// Adjust the GameConfig import if your project uses a different package.
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.repository.GameSessionRepository;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

/**
 * Tests game session REST endpoints, request validation, HTTP responses and repository
 * interactions.
 */
@WebMvcTest(GameSessionController.class)
class GameSessionControllerTest {
    private static final String URL = "/api/sessions";
    private static final String ADVANCE_URL = URL + "/1/advance";
    private static final String VALID =
            """
            {"baseHP":80,"gold":150,"steel":100,"coal":50,"food":75,"currentWave":3}
            """;

    @Autowired private MockMvc mockMvc;
    @MockBean private GameSessionRepository repository;
    @MockBean private GameConfig config;

    private GameSession session(int wave, GameStatus status) {
        return new GameSession("Player1", wave, 100, 100L, 80L, 60L, 100L, status);
    }

    @Nested
    class AdvanceTests {
        @BeforeEach
        void configureWaves() {
            when(config.waves()).thenReturn(GameConfig.defaults().waves());
        }

        private void stubSave(GameSession game) {
            when(repository.findById(1L)).thenReturn(Optional.of(game));
            when(repository.saveAndFlush(any(GameSession.class))).thenAnswer(i -> i.getArgument(0));
        }

        @Test
        void testAdvance() throws Exception {
            GameSession game = session(3, GameStatus.IN_PROGRESS);
            stubSave(game);
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.currentWave").value(4))
                    .andExpect(jsonPath("$.baseHp").value(80))
                    .andExpect(jsonPath("$.gold").value(150))
                    .andExpect(jsonPath("$.steel").value(100))
                    .andExpect(jsonPath("$.coal").value(50))
                    .andExpect(jsonPath("$.food").value(75))
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
            verify(repository).saveAndFlush(same(game));
            assertEquals(4, game.getCurrentWave());
        }

        @Test
        void testWin() throws Exception {
            GameSession game = session(10, GameStatus.IN_PROGRESS);
            stubSave(game);
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(
                                            VALID.replace(
                                                    "\"currentWave\":3", "\"currentWave\":10")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("WON"))
                    .andExpect(jsonPath("$.currentWave").value(10));
            verify(repository).saveAndFlush(same(game));
        }

        @Test
        void testLoss() throws Exception {
            GameSession game = session(3, GameStatus.IN_PROGRESS);
            stubSave(game);
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID.replace("\"baseHP\":80", "\"baseHP\":0")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("LOST"))
                    .andExpect(jsonPath("$.baseHp").value(0));
            verify(repository).saveAndFlush(same(game));
        }

        @Test
        void testMissingGame() throws Exception {
            when(repository.findById(1L)).thenReturn(Optional.empty());
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID))
                    .andExpect(status().isNotFound());
            verify(repository, never()).saveAndFlush(any());
        }

        @Test
        void testFinishedGames() throws Exception {
            for (GameStatus state : List.of(GameStatus.WON, GameStatus.LOST)) {
                GameSession game = session(10, state);
                when(repository.findById(1L)).thenReturn(Optional.of(game));
                mockMvc.perform(
                                patch(ADVANCE_URL)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(VALID))
                        .andExpect(status().isConflict());
                assertEquals(state, game.getStatus());
                assertEquals(100, game.getBaseHp());
            }
            verify(repository, never()).saveAndFlush(any());
        }

        @Test
        void testStaleRetryAndEndlessContinuation() throws Exception {
            GameSession game = session(10, GameStatus.IN_PROGRESS);
            stubSave(game);
            String wave10 = VALID.replace("\"currentWave\":3", "\"currentWave\":10");
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(wave10))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("WON"));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(wave10))
                    .andExpect(status().isConflict());
            String wave11 = wave10.replace("\"currentWave\":10", "\"currentWave\":11");
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(wave11))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.currentWave").value(11))
                    .andExpect(jsonPath("$.status").value("WON"));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(wave11))
                    .andExpect(status().isConflict());
            verify(repository, times(2)).saveAndFlush(same(game));
        }

        @Test
        void testStaleInProgressWave() throws Exception {
            GameSession game = session(4, GameStatus.IN_PROGRESS);
            when(repository.findById(1L)).thenReturn(Optional.of(game));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                    .andExpect(status().isConflict());
            assertEquals(100, game.getBaseHp());
            verify(repository, never()).saveAndFlush(any());
        }

        @Test
        void testConcurrentUpdateReturnsConflict() throws Exception {
            when(repository.findById(1L)).thenReturn(Optional.of(session(3, GameStatus.IN_PROGRESS)));
            when(repository.saveAndFlush(any(GameSession.class)))
                    .thenThrow(new OptimisticLockingFailureException("concurrent update"));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                    .andExpect(status().isConflict());
        }

        @Test
        void testSessionResponseSpellingAccepted() throws Exception {
            stubSave(session(3, GameStatus.IN_PROGRESS));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON)
                            .content(VALID.replace("baseHP", "baseHp")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.baseHp").value(80));
        }

        @Test
        void testVictoryUsesConfiguredWaveCount() throws Exception {
            when(config.waves()).thenReturn(GameConfig.defaults().waves().subList(0, 2));
            stubSave(session(2, GameStatus.IN_PROGRESS));
            mockMvc.perform(patch(ADVANCE_URL).contentType(MediaType.APPLICATION_JSON)
                            .content(VALID.replace("\"currentWave\":3", "\"currentWave\":2")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.currentWave").value(2))
                    .andExpect(jsonPath("$.status").value("WON"));
        }

        @Test
        void testNegativeResource() throws Exception {
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID.replace("\"gold\":150", "\"gold\":-1")))
                    .andExpect(status().isBadRequest());
            verifyNoInteractions(repository);
        }

        @Test
        void testMissingCurrentWave() throws Exception {
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID.replace(",\"currentWave\":3", "")))
                    .andExpect(status().isBadRequest());
            verifyNoInteractions(repository);
        }

        @Test
        void testNullHp() throws Exception {
            mockMvc.perform(
                            patch(ADVANCE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(VALID.replace("\"baseHP\":80", "\"baseHP\":null")))
                    .andExpect(status().isBadRequest());
            verifyNoInteractions(repository);
        }
    }

    @Nested
    class ListTests {
        @Test
        void testAllSessions() throws Exception {
            when(repository.findAll())
                    .thenReturn(
                            List.of(
                                    session(3, GameStatus.IN_PROGRESS),
                                    session(10, GameStatus.WON)));
            mockMvc.perform(get(URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));
            verify(repository).findAll();
            verify(repository, never()).findByStatus(any());
        }

        @Test
        void testFilterByStatus() throws Exception {
            for (GameStatus state :
                    List.of(GameStatus.IN_PROGRESS, GameStatus.WON, GameStatus.LOST)) {
                when(repository.findByStatus(state)).thenReturn(List.of(session(3, state)));
                mockMvc.perform(get(URL).param("status", state.name()))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andExpect(jsonPath("$[0].status").value(state.name()));
                verify(repository).findByStatus(state);
            }
            verify(repository, never()).findAll();
        }

        @Test
        void testEmptySessions() throws Exception {
            when(repository.findAll()).thenReturn(List.of());
            mockMvc.perform(get(URL)).andExpect(status().isOk()).andExpect(content().json("[]"));
        }

        @Test
        void testInvalidStatus() throws Exception {
            mockMvc.perform(get(URL).param("status", "INVALID")).andExpect(status().isBadRequest());
            verifyNoInteractions(repository);
        }
    }

    @Nested
    class GetTests {
        @Test
        void testGetGame() throws Exception {
            when(repository.findById(1L))
                    .thenReturn(Optional.of(session(3, GameStatus.IN_PROGRESS)));
            mockMvc.perform(get(URL + "/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.playerName").value("Player1"))
                    .andExpect(jsonPath("$.currentWave").value(3));
            verify(repository).findById(1L);
        }

        @Test
        void testGetMissingGame() throws Exception {
            when(repository.findById(1L)).thenReturn(Optional.empty());
            mockMvc.perform(get(URL + "/1")).andExpect(status().isNotFound());
        }
    }

    @Nested
    class StartTests {
        @Test
        void testStartGame() throws Exception {
            GameConfig.Resources stock = mock(GameConfig.Resources.class);
            when(stock.gold()).thenReturn(100L);
            when(stock.steel()).thenReturn(80L);
            when(stock.coal()).thenReturn(60L);
            when(stock.food()).thenReturn(100L);
            when(config.startingStock()).thenReturn(stock);
            when(config.baseHp()).thenReturn(100);
            when(repository.save(any(GameSession.class))).thenAnswer(i -> i.getArgument(0));
            mockMvc.perform(
                            post(URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"playerName\":\"Player1\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.playerName").value("Player1"))
                    .andExpect(jsonPath("$.currentWave").value(1))
                    .andExpect(jsonPath("$.baseHp").value(100))
                    .andExpect(jsonPath("$.gold").value(100))
                    .andExpect(jsonPath("$.steel").value(80))
                    .andExpect(jsonPath("$.coal").value(60))
                    .andExpect(jsonPath("$.food").value(100))
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
            verify(repository).save(any(GameSession.class));
        }
    }
}
