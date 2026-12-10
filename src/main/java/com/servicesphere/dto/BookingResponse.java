package com.servicesphere.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;

public record BookingResponse(
        Long id,
        Long customerId,
        String customerName,
        Long providerId,
        String providerName,
        Long categoryId,
        String categoryName,
        LocalDateTime scheduledAt,
        String serviceAddress,
        String description,
        BigDecimal quotedHourlyRate,
        BookingStatus status,
        LocalDateTime createdAt) {

    public static BookingResponse from(ServiceBooking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getCustomer().getId(),
                booking.getCustomer().getFullName(),
                booking.getProvider().getId(),
                booking.getProvider().getUser().getFullName(),
                booking.getCategory().getId(),
                booking.getCategory().getName(),
                booking.getScheduledAt(),
                booking.getServiceAddress(),
                booking.getDescription(),
                booking.getQuotedHourlyRate(),
                booking.getStatus(),
                booking.getCreatedAt());
    }
}
