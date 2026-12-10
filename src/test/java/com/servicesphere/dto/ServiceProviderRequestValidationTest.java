package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ServiceProviderRequestValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() { factory.close(); }

    @Test
    void acceptsValidProviderProfile() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void requiresExperienceYears() {
        var request = validRequest();
        request.setExperienceYears(null);
        assertViolation(request, "experienceYears");
    }

    @Test
    void rejectsNegativeExperienceYears() {
        var request = validRequest();
        request.setExperienceYears(-1);
        assertViolation(request, "experienceYears");
    }

    @Test
    void rejectsExperienceYearsAboveSixty() {
        var request = validRequest();
        request.setExperienceYears(61);
        assertViolation(request, "experienceYears");
    }

    @Test
    void requiresServiceArea() {
        var request = validRequest();
        request.setServiceArea("  ");
        assertViolation(request, "serviceArea");
    }

    @Test
    void rejectsServiceAreaLongerThan150Characters() {
        var request = validRequest();
        request.setServiceArea("a".repeat(151));
        assertViolation(request, "serviceArea");
    }

    @Test
    void requiresPositiveHourlyRate() {
        var request = validRequest();
        request.setHourlyRate(BigDecimal.ZERO);
        assertViolation(request, "hourlyRate");
    }

    @Test
    void requiresAtLeastOneCategory() {
        var request = validRequest();
        request.setCategoryIds(Set.of());
        assertViolation(request, "categoryIds");
    }

    @Test
    void rejectsNullCategoryIdentifiers() {
        var request = validRequest();
        var ids = new java.util.HashSet<Long>();
        ids.add(null);
        request.setCategoryIds(ids);

        var fields = validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
        assertTrue(fields.stream().anyMatch(path -> path.startsWith("categoryIds")),
                "Expected validation error for a null category identifier");
    }

    @Test
    void rejectsBioLongerThan1000Characters() {
        var request = validRequest();
        request.setBio("b".repeat(1001));
        assertViolation(request, "bio");
    }

    private static ServiceProviderRequest validRequest() {
        var request = new ServiceProviderRequest();
        request.setBio("Experienced home services professional");
        request.setExperienceYears(5);
        request.setServiceArea("Guntur");
        request.setHourlyRate(new BigDecimal("300.00"));
        request.setCategoryIds(Set.of(1L));
        return request;
    }

    private void assertViolation(ServiceProviderRequest request, String field) {
        var fields = validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
        assertTrue(fields.contains(field), "Expected validation error for " + field);
    }
}
