package com.servicesphere.dto;

public record ProviderRatingSummary(
        Long providerId,
        Double averageRating,
        Long reviewCount) {
}
