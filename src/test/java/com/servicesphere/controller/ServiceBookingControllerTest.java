package com.servicesphere.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

import com.servicesphere.dto.BookingResponse;
import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.dto.RescheduleBookingRequest;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.service.ServiceBookingService;

@ExtendWith(MockitoExtension.class)
class ServiceBookingControllerTest {
    @Mock private ServiceBookingService bookingService;
    @InjectMocks private ServiceBookingController controller;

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
    void createsBookingAndReturnsCreatedStatus() {
        CreateBookingRequest request = new CreateBookingRequest();
        BookingResponse expected = response(1L, BookingStatus.PENDING);
        when(bookingService.createBooking("customer@example.com", request)).thenReturn(expected);

        var result = controller.createBooking(request);

        assertEquals(201, result.getStatusCode().value());
        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsCurrentCustomersBookings() {
        List<BookingResponse> expected = List.of(response(1L, BookingStatus.PENDING));
        when(bookingService.getCustomerBookings("customer@example.com")).thenReturn(expected);

        var result = controller.getMyBookings();

        assertEquals(200, result.getStatusCode().value());
        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsBookingsAssignedToCurrentProvider() {
        List<BookingResponse> expected = List.of(response(2L, BookingStatus.ACCEPTED));
        when(bookingService.getProviderBookings("customer@example.com")).thenReturn(expected);

        var result = controller.getProviderBookings();

        assertEquals(200, result.getStatusCode().value());
        assertEquals(expected, result.getBody());
    }

    @Test
    void delegatesProviderStatusUpdate() {
        var expected = response(3L, BookingStatus.ACCEPTED);
        when(bookingService.updateProviderStatus("customer@example.com", 3L, BookingStatus.ACCEPTED))
                .thenReturn(expected);
        var request = new com.servicesphere.dto.UpdateBookingStatusRequest();
        request.setStatus(BookingStatus.ACCEPTED);

        var result = controller.updateStatus(3L, request);

        assertEquals(expected, result.getBody());
        verify(bookingService).updateProviderStatus("customer@example.com", 3L, BookingStatus.ACCEPTED);
    }

    @Test
    void delegatesCustomerCancellation() {
        var expected = response(4L, BookingStatus.CANCELLED);
        when(bookingService.cancelCustomerBooking("customer@example.com", 4L)).thenReturn(expected);

        var result = controller.cancelBooking(4L);

        assertEquals(expected, result.getBody());
        verify(bookingService).cancelCustomerBooking("customer@example.com", 4L);
    }

    @Test
    void delegatesCustomerReschedule() {
        RescheduleBookingRequest request = new RescheduleBookingRequest();
        request.setScheduledAt(LocalDateTime.now().plusDays(4));
        var expected = response(5L, BookingStatus.PENDING);
        when(bookingService.rescheduleCustomerBooking("customer@example.com", 5L, request)).thenReturn(expected);

        var result = controller.rescheduleBooking(5L, request);

        assertEquals(expected, result.getBody());
        verify(bookingService).rescheduleCustomerBooking("customer@example.com", 5L, request);
    }

    private BookingResponse response(Long id, BookingStatus status) {
        return new BookingResponse(id, 10L, "Customer", 20L, "Provider", 30L, "Cleaning",
                LocalDateTime.now().plusDays(1), "Service address", "Description",
                new BigDecimal("250.00"), status, LocalDateTime.now());
    }
}
