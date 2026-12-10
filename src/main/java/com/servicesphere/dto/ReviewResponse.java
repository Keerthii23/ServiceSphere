package com.servicesphere.dto;

import java.time.LocalDateTime;

import com.servicesphere.entity.ServiceReview;

public record ReviewResponse(
        Long id,
        Long bookingId,
        Long providerId,
        String customerName,
        Integer rating,
        String comment,
        LocalDateTime createdAt) {

    public static ReviewResponse from(ServiceReview review) {
        return new ReviewResponse(
                review.getId(),
                review.getBooking().getId(),
                review.getProvider().getId(),
                review.getCustomer().getFullName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
