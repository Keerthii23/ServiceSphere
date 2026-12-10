package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;

class BookingResponseTest {

    @Test
    void mapsBookingAndRelatedEntityDetailsToResponse() {
        User customer = new User();
        customer.setId(11L);
        customer.setFullName("Customer One");

        User providerUser = new User();
        providerUser.setId(22L);
        providerUser.setFullName("Provider One");

        ServiceProvider provider = new ServiceProvider();
        provider.setId(33L);
        provider.setUser(providerUser);

        ServiceCategory category = new ServiceCategory("Cleaning", "Home cleaning", null);
        category.setId(44L);

        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(2);
        LocalDateTime createdAt = LocalDateTime.now();
        ServiceBooking booking = new ServiceBooking();
        booking.setId(55L);
        booking.setCustomer(customer);
        booking.setProvider(provider);
        booking.setCategory(category);
        booking.setScheduledAt(scheduledAt);
        booking.setServiceAddress("12 Main Road");
        booking.setDescription("Deep cleaning");
        booking.setQuotedHourlyRate(new BigDecimal("450.00"));
        booking.setStatus(BookingStatus.ACCEPTED);

        BookingResponse response = BookingResponse.from(booking);

        assertEquals(55L, response.id());
        assertEquals(11L, response.customerId());
        assertEquals("Customer One", response.customerName());
        assertEquals(33L, response.providerId());
        assertEquals("Provider One", response.providerName());
        assertEquals(44L, response.categoryId());
        assertEquals("Cleaning", response.categoryName());
        assertEquals(scheduledAt, response.scheduledAt());
        assertEquals("12 Main Road", response.serviceAddress());
        assertEquals("Deep cleaning", response.description());
        assertEquals(new BigDecimal("450.00"), response.quotedHourlyRate());
        assertEquals(BookingStatus.ACCEPTED, response.status());
        assertNull(response.createdAt());
    }
}
