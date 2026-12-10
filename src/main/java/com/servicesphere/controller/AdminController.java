package com.servicesphere.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.ServiceProviderResponse;
import com.servicesphere.dto.UpdateProviderVerificationRequest;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.mapper.ServiceProviderMapper;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceProviderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ServiceProviderService providerService;
    private final ServiceProviderMapper providerMapper;
    private final UserRepository userRepository;

    public AdminController(
            ServiceProviderService providerService,
            ServiceProviderMapper providerMapper,
            UserRepository userRepository) {
        this.providerService = providerService;
        this.providerMapper = providerMapper;
        this.userRepository = userRepository;
    }

    @GetMapping("/providers/pending")
    public ResponseEntity<List<ServiceProviderResponse>> getPendingProviders() {
        requireAdmin();
        List<ServiceProviderResponse> providers = providerService.getPendingProviders()
                .stream()
                .map(providerMapper::toResponse)
                .toList();
        return ResponseEntity.ok(providers);
    }

    @PatchMapping("/providers/{providerId}/verification")
    public ResponseEntity<ServiceProviderResponse> updateProviderVerification(
            @PathVariable Long providerId,
            @Valid @RequestBody UpdateProviderVerificationRequest request) {
        requireAdmin();

        try {
            ServiceProvider provider = providerService.updateVerificationStatus(
                    providerId, request.getVerificationStatus());
            return ResponseEntity.ok(providerMapper.toResponse(provider));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    exception.getMessage(),
                    exception);
        }
    }

    private User requireAdmin() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (!"ADMIN".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only administrators can review provider profiles.");
        }
        return user;
    }
}
