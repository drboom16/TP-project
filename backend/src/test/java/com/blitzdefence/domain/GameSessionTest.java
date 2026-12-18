package com.blitzdefence.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Tests game advancement, resource updates and game status transitions. */
class GameSessionTest {
    private GameSession session(int wave, GameStatus status) {
        return new GameSession("Player1", wave, 100, 100L, 80L, 60L, 100L, status);
    }

    @Test
    void testAdvanceUpdatesResourcesAndWave() {
        GameSession game = session(3, GameStatus.IN_PROGRESS);
        game.advance(80, 150L, 100L, 50L, 75L);
        assertState(game, 4, 80, GameStatus.IN_PROGRESS);
    }

    @Test
    void testAdvanceToFinalWave() {
        GameSession game = session(9, GameStatus.IN_PROGRESS);
        game.advance(80, 150L, 100L, 50L, 75L);
        assertState(game, 10, 80, GameStatus.IN_PROGRESS);
    }

    @Test
    void testWin() {
        GameSession game = session(10, GameStatus.IN_PROGRESS);
        game.advance(80, 150L, 100L, 50L, 75L);
        assertState(game, 10, 80, GameStatus.WON);
    }

    @Test
    void testLoss() {
        GameSession game = session(3, GameStatus.IN_PROGRESS);
        game.advance(0, 150L, 100L, 50L, 75L);
        assertState(game, 3, 0, GameStatus.LOST);
    }

    @Test
    void testLossOnFinalWave() {
        GameSession game = session(10, GameStatus.IN_PROGRESS);
        game.advance(0, 150L, 100L, 50L, 75L);
        assertState(game, 10, 0, GameStatus.LOST);
    }

    private void assertState(GameSession game, int wave, int hp, GameStatus status) {
        assertAll(
                () -> assertEquals(wave, game.getCurrentWave()),
                () -> assertEquals(hp, game.getBaseHp()),
                () -> assertEquals(150L, game.getGold()),
                () -> assertEquals(100L, game.getSteel()),
                () -> assertEquals(50L, game.getCoal()),
                () -> assertEquals(75L, game.getFood()),
                () -> assertEquals(status, game.getStatus()),
                () -> assertEquals("Player1", game.getPlayerName()));
    }
}
