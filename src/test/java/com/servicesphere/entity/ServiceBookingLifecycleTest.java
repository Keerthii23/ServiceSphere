package com.servicesphere.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class ServiceBookingLifecycleTest {

    @Test
    void onCreateSetsCreationTimeAndDefaultsNullStatusToPending() {
        ServiceBooking booking = new ServiceBooking();
        booking.setStatus(null);
        LocalDateTime beforeCallback = LocalDateTime.now();

        booking.onCreate();

        LocalDateTime afterCallback = LocalDateTime.now();
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertNotNull(booking.getCreatedAt());
        assertFalse(booking.getCreatedAt().isBefore(beforeCallback));
        assertFalse(booking.getCreatedAt().isAfter(afterCallback));
    }

    @Test
    void onCreatePreservesAnExplicitBookingStatus() {
        ServiceBooking booking = new ServiceBooking();
        booking.setStatus(BookingStatus.ACCEPTED);

        booking.onCreate();

        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
        assertNotNull(booking.getCreatedAt());
    }
}
