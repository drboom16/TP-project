package com.blitzdefence.dto;

import static org.junit.jupiter.api.Assertions.*;

import com.blitzdefence.web.dto.AdvanceGameRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests the validation constraints for game advancement requests. */
class AdvanceGameRequestTest {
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
                validator.validate(new AdvanceGameRequest(80, 150L, 100L, 50L, 75L, 3)).isEmpty());
    }

    @Test
    void testZeroValues() {
        assertTrue(validator.validate(new AdvanceGameRequest(0, 0L, 0L, 0L, 0L, 0)).isEmpty());
    }

    @Test
    void testNullBaseHP() {
        assertInvalidField(new AdvanceGameRequest(null, 150L, 100L, 50L, 75L, 3), "baseHP");
    }

    @Test
    void testNegativeBaseHP() {
        assertInvalidField(new AdvanceGameRequest(-1, 150L, 100L, 50L, 75L, 3), "baseHP");
    }

    @Test
    void testNullGold() {
        assertInvalidField(new AdvanceGameRequest(80, null, 100L, 50L, 75L, 3), "gold");
    }

    @Test
    void testNegativeGold() {
        assertInvalidField(new AdvanceGameRequest(80, -1L, 100L, 50L, 75L, 3), "gold");
    }

    @Test
    void testNullSteel() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, null, 50L, 75L, 3), "steel");
    }

    @Test
    void testNegativeSteel() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, -1L, 50L, 75L, 3), "steel");
    }

    @Test
    void testNullCoal() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, null, 75L, 3), "coal");
    }

    @Test
    void testNegativeCoal() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, -1L, 75L, 3), "coal");
    }

    @Test
    void testNullFood() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, 50L, null, 3), "food");
    }

    @Test
    void testNegativeFood() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, 50L, -1L, 3), "food");
    }

    @Test
    void testNullCurrentWave() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, 50L, 75L, null), "currentWave");
    }

    @Test
    void testNegativeCurrentWave() {
        assertInvalidField(new AdvanceGameRequest(80, 150L, 100L, 50L, 75L, -1), "currentWave");
    }

    private void assertInvalidField(AdvanceGameRequest request, String field) {
        var violations = validator.validate(request);
        assertEquals(1, violations.size());
        assertEquals(field, violations.iterator().next().getPropertyPath().toString());
    }
}
