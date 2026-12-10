package com.servicesphere.dto;

public record AdminDashboardSummary(
        long pendingProviders,
        long activeBookings,
        long completedBookings,
        long totalCustomers,
        long totalProviders,
        long availableProviders) {
}
