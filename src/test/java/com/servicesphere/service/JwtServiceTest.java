package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private static final String SECRET =
            "unit-test-jwt-secret-key-with-at-least-32-bytes";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 60_000L);
    }

    @Test
    void generatedTokenContainsTheSuppliedEmail() {
        String token = jwtService.generateToken("customer@example.com");

        assertEquals("customer@example.com", jwtService.extractEmail(token));
    }

    @Test
    void tokenIsValidForItsOriginalEmail() {
        String token = jwtService.generateToken("customer@example.com");

        assertTrue(jwtService.isTokenValid(token, "customer@example.com"));
    }

    @Test
    void tokenIsNotValidForDifferentEmail() {
        String token = jwtService.generateToken("customer@example.com");

        assertFalse(jwtService.isTokenValid(token, "another@example.com"));
    }

    @Test
    void malformedTokenIsRejected() {
        assertThrows(JwtException.class, () -> jwtService.extractEmail("not-a-jwt"));
    }

    @Test
    void expiredTokenIsRejectedDuringValidation() {
        JwtService shortLivedService = new JwtService(SECRET, -1L);
        String token = shortLivedService.generateToken("customer@example.com");

        assertThrows(JwtException.class,
                () -> shortLivedService.isTokenValid(token, "customer@example.com"));
    }
}
