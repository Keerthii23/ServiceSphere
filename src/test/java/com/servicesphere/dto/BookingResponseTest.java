package com.servicesphere.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
        User customer = mock(User.class);
        when(customer.getId()).thenReturn(11L);
        when(customer.getFullName()).thenReturn("Customer One");

        User providerUser = mock(User.class);
        when(providerUser.getFullName()).thenReturn("Provider One");

        ServiceProvider provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(33L);
        when(provider.getUser()).thenReturn(providerUser);

        ServiceCategory category = new ServiceCategory("Cleaning", "Home cleaning", null);
        category.setId(44L);

        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(2);
        ServiceBooking booking = mock(ServiceBooking.class);
        when(booking.getId()).thenReturn(55L);
        when(booking.getCustomer()).thenReturn(customer);
        when(booking.getProvider()).thenReturn(provider);
        when(booking.getCategory()).thenReturn(category);
        when(booking.getScheduledAt()).thenReturn(scheduledAt);
        when(booking.getServiceAddress()).thenReturn("12 Main Road");
        when(booking.getDescription()).thenReturn("Deep cleaning");
        when(booking.getQuotedHourlyRate()).thenReturn(new BigDecimal("450.00"));
        when(booking.getStatus()).thenReturn(BookingStatus.ACCEPTED);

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
