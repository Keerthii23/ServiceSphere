package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Set;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreateBookingRequestValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void acceptsACompleteFutureBookingRequest() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void requiresProviderId() {
        var request = validRequest();
        request.setProviderId(null);
        assertViolation(request, "providerId");
    }

    @Test
    void requiresCategoryId() {
        var request = validRequest();
        request.setCategoryId(null);
        assertViolation(request, "categoryId");
    }

    @Test
    void requiresScheduledTime() {
        var request = validRequest();
        request.setScheduledAt(null);
        assertViolation(request, "scheduledAt");
    }

    @Test
    void rejectsPastScheduledTime() {
        var request = validRequest();
        request.setScheduledAt(LocalDateTime.now().minusDays(1));
        assertViolation(request, "scheduledAt");
    }

    @Test
    void requiresNonBlankServiceAddress() {
        var request = validRequest();
        request.setServiceAddress("   ");
        assertViolation(request, "serviceAddress");
    }

    @Test
    void rejectsServiceAddressLongerThan500Characters() {
        var request = validRequest();
        request.setServiceAddress("a".repeat(501));
        assertViolation(request, "serviceAddress");
    }

    @Test
    void rejectsDescriptionLongerThan2000Characters() {
        var request = validRequest();
        request.setDescription("d".repeat(2001));
        assertViolation(request, "description");
    }

    private static CreateBookingRequest validRequest() {
        var request = new CreateBookingRequest();
        request.setProviderId(1L);
        request.setCategoryId(2L);
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setServiceAddress("12 Main Street");
        request.setDescription("Repair service");
        return request;
    }

    private void assertViolation(CreateBookingRequest request, String property) {
        Set<String> properties = validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
        assertTrue(properties.contains(property), "Expected validation violation for " + property);
    }
}
