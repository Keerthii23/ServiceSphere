package com.servicesphere.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.servicesphere.dto.CustomerProfileRequest;
import com.servicesphere.dto.CustomerProfileResponse;
import com.servicesphere.service.CustomerProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customers/me")
public class CustomerProfileController {
    private final CustomerProfileService profileService;

    public CustomerProfileController(CustomerProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<CustomerProfileResponse> getProfile() {
        return ResponseEntity.ok(profileService.getProfile(currentEmail()));
    }

    @PutMapping
    public ResponseEntity<CustomerProfileResponse> updateProfile(
            @Valid @RequestBody CustomerProfileRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(currentEmail(), request));
    }

    private String currentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
