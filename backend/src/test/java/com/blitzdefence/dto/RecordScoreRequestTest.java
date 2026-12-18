package com.blitzdefence.dto;

import static org.junit.jupiter.api.Assertions.*;

import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.web.dto.RecordScoreRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests the validation constraints for leaderboard score submissions. */
class RecordScoreRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void testValidRequest() {
        assertTrue(
                validator
                        .validate(new RecordScoreRequest("Player1", 15, GameStatus.LOST))
                        .isEmpty());
    }

    @Test
    void testBlankPlayerName() {
        assertInvalidField(new RecordScoreRequest("   ", 15, GameStatus.LOST), "playerName");
    }

    @Test
    void testEmptyPlayerName() {
        assertInvalidField(new RecordScoreRequest("", 15, GameStatus.LOST), "playerName");
    }

    @Test
    void testNullPlayerName() {
        assertInvalidField(new RecordScoreRequest(null, 15, GameStatus.LOST), "playerName");
    }

    @Test
    void testNegativeWave() {
        assertInvalidField(new RecordScoreRequest("Player1", -1, GameStatus.LOST), "waveReached");
    }

    @Test
    void testZeroWave() {
        assertTrue(
                validator
                        .validate(new RecordScoreRequest("Player1", 0, GameStatus.LOST))
                        .isEmpty());
    }

    @Test
    void testNullStatus() {
        assertInvalidField(new RecordScoreRequest("Player1", 15, null), "finalStatus");
    }

    @Test
    void testInProgressStatus() {
        assertInvalidField(
                new RecordScoreRequest("Player1", 15, GameStatus.IN_PROGRESS), "validFinalStatus");
    }

    private void assertInvalidField(RecordScoreRequest request, String field) {
        var violations = validator.validate(request);
        assertEquals(1, violations.size());
        assertEquals(field, violations.iterator().next().getPropertyPath().toString());
    }
}
