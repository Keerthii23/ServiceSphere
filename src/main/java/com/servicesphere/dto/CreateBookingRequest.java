package com.servicesphere.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateBookingRequest {
    @NotNull
    private Long providerId;

    @NotNull
    private Long categoryId;

    @NotNull
    @Future
    private LocalDateTime scheduledAt;

    @NotBlank
    @Size(max = 500)
    private String serviceAddress;

    @Size(max = 2000)
    private String description;

    public Long getProviderId() { return providerId; }
    public void setProviderId(Long providerId) { this.providerId = providerId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }
    public String getServiceAddress() { return serviceAddress; }
    public void setServiceAddress(String serviceAddress) { this.serviceAddress = serviceAddress; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
