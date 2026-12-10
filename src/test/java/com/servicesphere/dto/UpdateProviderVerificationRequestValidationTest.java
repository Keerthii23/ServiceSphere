package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UpdateProviderVerificationRequestValidationTest {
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
    void acceptsVerifiedAndRejectedStatuses() {
        assertTrue(validator.validate(new UpdateProviderVerificationRequest("VERIFIED")).isEmpty());
        assertTrue(validator.validate(new UpdateProviderVerificationRequest("REJECTED")).isEmpty());
    }

    @Test
    void rejectsPendingOrUnknownStatuses() {
        assertFalse(validator.validate(new UpdateProviderVerificationRequest("PENDING")).isEmpty());
        assertFalse(validator.validate(new UpdateProviderVerificationRequest("UNKNOWN")).isEmpty());
    }

    @Test
    void requiresVerificationStatus() {
        assertFalse(validator.validate(new UpdateProviderVerificationRequest()).isEmpty());
    }
}
