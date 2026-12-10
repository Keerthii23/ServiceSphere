package com.servicesphere.dto;

import jakarta.validation.constraints.NotNull;

public class UpdateProviderAvailabilityRequest {

    @NotNull(message = "Availability is required")
    private Boolean available;

    public UpdateProviderAvailabilityRequest() {
    }

    public UpdateProviderAvailabilityRequest(Boolean available) {
        this.available = available;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
