package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreateReviewRequestValidationTest {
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
    void acceptsRatingsBetweenOneAndFive() {
        for (int rating = 1; rating <= 5; rating++) {
            assertTrue(validator.validate(new CreateReviewRequest(rating, "Good service")).isEmpty());
        }
    }

    @Test
    void rejectsRatingsOutsideRange() {
        assertFalse(validator.validate(new CreateReviewRequest(0, "Bad")).isEmpty());
        assertFalse(validator.validate(new CreateReviewRequest(6, "Bad")).isEmpty());
    }

    @Test
    void requiresRating() {
        assertFalse(validator.validate(new CreateReviewRequest(null, "No rating")).isEmpty());
    }

    @Test
    void limitsCommentLength() {
        assertFalse(validator.validate(new CreateReviewRequest(5, "x".repeat(1001))).isEmpty());
    }
}
