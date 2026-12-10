package com.servicesphere.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.servicesphere.dto.CreateReviewRequest;
import com.servicesphere.dto.ReviewResponse;
import com.servicesphere.dto.ProviderRatingSummary;
import com.servicesphere.service.ServiceReviewService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class ServiceReviewController {

    private final ServiceReviewService reviewService;

    public ServiceReviewController(ServiceReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/bookings/{bookingId}/review")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable Long bookingId,
            @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(currentEmail(), bookingId, request));
    }

    @GetMapping("/bookings/reviewed")
    public ResponseEntity<List<Long>> getReviewedBookingIds() {
        return ResponseEntity.ok(reviewService.getReviewedBookingIds(currentEmail()));
    }

    @GetMapping("/providers/{providerId}/reviews")
    public ResponseEntity<List<ReviewResponse>> getProviderReviews(@PathVariable Long providerId) {
        return ResponseEntity.ok(reviewService.getProviderReviews(providerId));
    }

    @GetMapping("/providers/{providerId}/reviews/page")
    public ResponseEntity<Page<ReviewResponse>> getProviderReviewsPage(
            @PathVariable Long providerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be zero or greater and size must be between 1 and 50.");
        }
        Pageable pageable = PageRequest.of(
                page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(reviewService.getProviderReviews(providerId, pageable));
    }

    @GetMapping("/reviews/provider-summaries")
    public ResponseEntity<List<ProviderRatingSummary>> getProviderRatingSummaries() {
        return ResponseEntity.ok(reviewService.getProviderRatingSummaries());
    }

    private String currentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
