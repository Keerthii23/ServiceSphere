
package com.servicesphere.controller;

import java.util.List;
import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.ServiceProviderRequest;
import com.servicesphere.dto.UpdateProviderAvailabilityRequest;
import com.servicesphere.dto.ServiceProviderResponse;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.mapper.ServiceProviderMapper;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceProviderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/providers")
public class ServiceProviderController {

    private final ServiceProviderService providerService;
    private final ServiceProviderMapper providerMapper;
    private final UserRepository userRepository;

    public ServiceProviderController(
            ServiceProviderService providerService,
            ServiceProviderMapper providerMapper,
            UserRepository userRepository) {

        this.providerService = providerService;
        this.providerMapper = providerMapper;
        this.userRepository = userRepository;
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ServiceProviderResponse>> searchProviders(
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minRate,
            @RequestParam(required = false) BigDecimal maxRate,
            @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be between 1 and 50.");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        try {
            Page<ServiceProviderResponse> results = providerService.searchVerifiedProviders(
                    area, categoryId, minRate, maxRate, available, pageable)
                    .map(providerMapper::toResponse);
            return ResponseEntity.ok(results);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    // Get all verified service providers
    @GetMapping
    public ResponseEntity<List<ServiceProviderResponse>> getVerifiedProviders() {

        List<ServiceProviderResponse> providers = providerService
                .getVerifiedProviders()
                .stream()
                .map(providerMapper::toResponse)
                .toList();

        return ResponseEntity.ok(providers);
    }

    // Get all available service providers
    @GetMapping("/available")
    public ResponseEntity<List<ServiceProviderResponse>> getAvailableProviders() {

        List<ServiceProviderResponse> providers = providerService
                .getAvailableProviders()
                .stream()
                .map(providerMapper::toResponse)
                .toList();

        return ResponseEntity.ok(providers);
    }

    // Get the logged-in provider's own profile
    @GetMapping("/me")
    public ResponseEntity<ServiceProviderResponse> getMyProviderProfile() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (!"PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can access provider profiles.");
        }

        if (!providerService.providerExistsForUser(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Provider profile not found.");
        }

        ServiceProvider provider =
                providerService.getProviderByUserId(user.getId());

        ServiceProviderResponse response =
                providerMapper.toResponse(provider);

        return ResponseEntity.ok(response);
    }

    // Update the authenticated provider's professional profile
    @PutMapping("/me/profile")
    public ResponseEntity<ServiceProviderResponse> updateMyProviderProfile(
            @Valid @RequestBody ServiceProviderRequest request) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (!"PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can update provider profiles.");
        }

        if (!providerService.providerExistsForUser(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Provider profile not found.");
        }

        try {
            ServiceProvider provider = providerService.updateProviderProfile(user.getId(), request);
            return ResponseEntity.ok(providerMapper.toResponse(provider));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception);
        }
    }

    // Update the authenticated provider's availability after verification
    @PatchMapping("/me/availability")
    public ResponseEntity<ServiceProviderResponse> updateMyAvailability(
            @Valid @RequestBody UpdateProviderAvailabilityRequest request) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (!"PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can change provider availability.");
        }

        if (!providerService.providerExistsForUser(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Provider profile not found.");
        }

        ServiceProvider provider;
        try {
            provider = providerService.updateAvailability(user.getId(), request.getAvailable());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception);
        }

        return ResponseEntity.ok(providerMapper.toResponse(provider));
    }

    // Get a service provider by ID
    @GetMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> getProviderById(
            @PathVariable Long id) {

        ServiceProvider provider = providerService.getProviderById(id);
        if (!"VERIFIED".equals(provider.getVerificationStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Service provider not found.");
        }

        ServiceProviderResponse response =
                providerMapper.toResponse(provider);

        return ResponseEntity.ok(response);
    }

    // Create a provider profile
    @PostMapping("/profile")
    public ResponseEntity<ServiceProviderResponse> createProviderProfile(
            @Valid @RequestBody ServiceProviderRequest request) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (!"PROVIDER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only service providers can create provider profiles.");
        }

        ServiceProvider provider;
        try {
            provider = providerService.createProviderProfile(user, request);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage(),
                    exception);
        }

        ServiceProviderResponse response =
                providerMapper.toResponse(provider);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}
