package com.servicesphere.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.servicesphere.dto.CreateReviewRequest;
import com.servicesphere.dto.ReviewResponse;
import com.servicesphere.service.ServiceReviewService;

@ExtendWith(MockitoExtension.class)
class ServiceReviewControllerTest {

    @Mock private ServiceReviewService reviewService;
    @InjectMocks private ServiceReviewController controller;

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("customer@example.com", "token"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsReviewAndReturnsCreatedStatus() {
        CreateReviewRequest request = new CreateReviewRequest(5, "Excellent");
        ReviewResponse expected = new ReviewResponse(1L, 7L, 33L, "Customer", 5, "Excellent", null);
        when(reviewService.createReview("customer@example.com", 7L, request)).thenReturn(expected);

        var result = controller.createReview(7L, request);

        assertEquals(201, result.getStatusCode().value());
        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsReviewedBookingIdsForCurrentCustomer() {
        when(reviewService.getReviewedBookingIds("customer@example.com")).thenReturn(List.of(7L, 8L));

        var result = controller.getReviewedBookingIds();

        assertEquals(List.of(7L, 8L), result.getBody());
    }

    @Test
    void returnsProviderRatingSummaries() {
        List<com.servicesphere.dto.ProviderRatingSummary> expected = List.of(
                new com.servicesphere.dto.ProviderRatingSummary(33L, 4.5, 2L));
        when(reviewService.getProviderRatingSummaries()).thenReturn(expected);

        var result = controller.getProviderRatingSummaries();

        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsProviderReviews() {
        List<ReviewResponse> expected = List.of(
                new ReviewResponse(1L, 7L, 33L, "Customer", 5, "Excellent", null));
        when(reviewService.getProviderReviews(33L)).thenReturn(expected);

        var result = controller.getProviderReviews(33L);

        assertEquals(expected, result.getBody());
    }
}
