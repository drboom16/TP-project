package com.blitzdefence.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.domain.ScoreEntry;
import com.blitzdefence.repository.ScoreEntryRepository;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

/** Tests leaderboard REST endpoints, request validation and repository interactions. */
@WebMvcTest(ScoreController.class)
class ScoreControllerTest {

    private static final String SCORE_URL = "/api/scores";

    @Autowired private MockMvc mockMvc;

    @MockBean private ScoreEntryRepository repository;

    @Nested
    class LeaderboardTests {

        @Test
        void testLeaderboard() throws Exception {
            when(repository.findTop10ByOrderByWaveReachedDesc())
                    .thenReturn(
                            List.of(
                                    new ScoreEntry("Player1", 20, GameStatus.LOST),
                                    new ScoreEntry("Player2", 10, GameStatus.LOST)));

            mockMvc.perform(get(SCORE_URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].playerName").value("Player1"))
                    .andExpect(jsonPath("$[0].waveReached").value(20))
                    .andExpect(jsonPath("$[1].playerName").value("Player2"))
                    .andExpect(jsonPath("$[1].waveReached").value(10));

            verify(repository).findTop10ByOrderByWaveReachedDesc();
        }

        @Test
        void testEmptyLeaderboard() throws Exception {
            when(repository.findTop10ByOrderByWaveReachedDesc()).thenReturn(List.of());

            mockMvc.perform(get(SCORE_URL))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(repository).findTop10ByOrderByWaveReachedDesc();
        }

        @Test
        void testLeaderboardTop10Limit() throws Exception {
            List<ScoreEntry> scores = new ArrayList<>();

            for (int i = 15; i >= 6; i--) {
                scores.add(new ScoreEntry("Player" + i, i, GameStatus.LOST));
            }

            when(repository.findTop10ByOrderByWaveReachedDesc()).thenReturn(scores);

            mockMvc.perform(get(SCORE_URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(10))
                    .andExpect(jsonPath("$[0].waveReached").value(15))
                    .andExpect(jsonPath("$[9].waveReached").value(6));

            verify(repository).findTop10ByOrderByWaveReachedDesc();
        }
    }

    @Nested
    class RecordScoreTests {

        @Test
        void testRecordScore() throws Exception {
            when(repository.save(any(ScoreEntry.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            mockMvc.perform(
                            post(SCORE_URL)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(
                                            """
                                            {"playerName":"Player1","waveReached":15,"finalStatus":"LOST"}
                                            """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.playerName").value("Player1"))
                    .andExpect(jsonPath("$.waveReached").value(15))
                    .andExpect(jsonPath("$.finalStatus").value("LOST"));

            ArgumentCaptor<ScoreEntry> captor = ArgumentCaptor.forClass(ScoreEntry.class);
            verify(repository).save(captor.capture());

            ScoreEntry entry = captor.getValue();
            assertEquals("Player1", entry.getPlayerName());
            assertEquals(15, entry.getWaveReached());
            assertEquals(GameStatus.LOST, entry.getFinalStatus());
        }

        @Test
        void testBlankPlayerName() throws Exception {
            assertRejected(
                    """
                    {"playerName":"   ","waveReached":15,"finalStatus":"LOST"}
                    """);
        }

        @Test
        void testMissingPlayerName() throws Exception {
            assertRejected(
                    """
                    {"waveReached":15,"finalStatus":"LOST"}
                    """);
        }

        @Test
        void testNegativeWave() throws Exception {
            assertRejected(
                    """
                    {"playerName":"Player1","waveReached":-1,"finalStatus":"LOST"}
                    """);
        }

        @Test
        void testMissingWave() throws Exception {
            assertRejected("""
                    {"playerName":"Player1","finalStatus":"LOST"}
                    """);
        }

        @Test
        void testNullWave() throws Exception {
            assertRejected("""
                    {"playerName":"Player1","waveReached":null,"finalStatus":"LOST"}
                    """);
        }

        @Test
        void testZeroWave() throws Exception {
            when(repository.save(any(ScoreEntry.class))).thenAnswer(i -> i.getArgument(0));
            mockMvc.perform(post(SCORE_URL).contentType(MediaType.APPLICATION_JSON).content("""
                    {"playerName":"Player1","waveReached":0,"finalStatus":"LOST"}
                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.waveReached").value(0));
        }

        @Test
        void testMissingStatus() throws Exception {
            assertRejected(
                    """
                    {"playerName":"Player1","waveReached":15}
                    """);
        }

        @Test
        void testInvalidStatus() throws Exception {
            assertRejected(
                    """
                    {"playerName":"Player1","waveReached":15,"finalStatus":"INVALID_STATUS"}
                    """);
        }

        @Test
        void testNullStatus() throws Exception {
            assertRejected(
                    """
                    {"playerName":"Player1","waveReached":15,"finalStatus":"null"}
                    """);
        }

        @Test
        void testInProgressStatus() throws Exception {
            assertRejected(
                    """
                    {"playerName":"Player1","waveReached":15,"finalStatus":"IN_PROGRESS"}
                    """);
        }

        @Test
        void testMalformedJson() throws Exception {
            assertRejected("{");
        }

        private void assertRejected(String json) throws Exception {
            mockMvc.perform(post(SCORE_URL).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());

            verify(repository, never()).save(any(ScoreEntry.class));
        }
    }
}
