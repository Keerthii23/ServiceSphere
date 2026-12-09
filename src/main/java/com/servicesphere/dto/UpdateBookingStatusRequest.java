package com.servicesphere.dto;

import com.servicesphere.entity.BookingStatus;

import jakarta.validation.constraints.NotNull;

public class UpdateBookingStatusRequest {
    @NotNull
    private BookingStatus status;

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
}
