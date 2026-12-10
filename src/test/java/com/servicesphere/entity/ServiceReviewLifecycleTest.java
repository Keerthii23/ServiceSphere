package com.servicesphere.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class ServiceReviewLifecycleTest {

    @Test
    void onCreateInitializesImmutableCreationTimestamp() {
        ServiceReview review = new ServiceReview();
        LocalDateTime beforeCallback = LocalDateTime.now();

        review.onCreate();

        LocalDateTime afterCallback = LocalDateTime.now();
        assertNotNull(review.getCreatedAt());
        assertFalse(review.getCreatedAt().isBefore(beforeCallback));
        assertFalse(review.getCreatedAt().isAfter(afterCallback));
    }
}
