package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UpdateProviderAvailabilityRequestValidationTest {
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
    void acceptsTrueOrFalseAvailabilityValues() {
        assertTrue(validator.validate(new UpdateProviderAvailabilityRequest(true)).isEmpty());
        assertTrue(validator.validate(new UpdateProviderAvailabilityRequest(false)).isEmpty());
    }

    @Test
    void requiresAvailabilityValue() {
        assertTrue(validator.validate(new UpdateProviderAvailabilityRequest()).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("available")));
    }
}
