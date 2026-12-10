package com.servicesphere.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.servicesphere.dto.BookingResponse;
import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.dto.RescheduleBookingRequest;
import com.servicesphere.dto.UpdateBookingStatusRequest;
import com.servicesphere.service.ServiceBookingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
public class ServiceBookingController {
    private final ServiceBookingService bookingService;

    public ServiceBookingController(ServiceBookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(currentEmail(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> getMyBookings() {
        return ResponseEntity.ok(bookingService.getCustomerBookings(currentEmail()));
    }

    @GetMapping("/provider")
    public ResponseEntity<List<BookingResponse>> getProviderBookings() {
        return ResponseEntity.ok(bookingService.getProviderBookings(currentEmail()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<BookingResponse> updateStatus(@PathVariable Long id,
            @Valid @RequestBody UpdateBookingStatusRequest request) {
        return ResponseEntity.ok(bookingService.updateProviderStatus(currentEmail(), id, request.getStatus()));
    }

    @PatchMapping("/{id}/schedule")
    public ResponseEntity<BookingResponse> rescheduleBooking(@PathVariable Long id,
            @Valid @RequestBody RescheduleBookingRequest request) {
        return ResponseEntity.ok(bookingService.rescheduleCustomerBooking(currentEmail(), id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.cancelCustomerBooking(currentEmail(), id));
    }

    private String currentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
