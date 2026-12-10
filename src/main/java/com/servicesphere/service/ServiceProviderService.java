
package com.servicesphere.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicesphere.dto.ServiceProviderRequest;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;

@Service
@Transactional(readOnly = true)
public class ServiceProviderService {

    private final ServiceProviderRepository providerRepository;
    private final ServiceCategoryRepository categoryRepository;

    public ServiceProviderService(
            ServiceProviderRepository providerRepository,
            ServiceCategoryRepository categoryRepository) {
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<ServiceProvider> getAllProviders() {
        return providerRepository.findAll();
    }

    public ServiceProvider getProviderById(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Service provider not found with ID: " + id));
    }

    public ServiceProvider getProviderByUserId(Long userId) {
        return providerRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Service provider not found for user ID: " + userId));
    }

    public List<ServiceProvider> getVerifiedProviders() {
        return providerRepository.findByVerificationStatus("VERIFIED");
    }

    public Page<ServiceProvider> searchVerifiedProviders(
            String area, Long categoryId, BigDecimal minRate, BigDecimal maxRate,
            Boolean available, Pageable pageable) {
        String normalizedArea = area == null || area.isBlank() ? null : area.trim();
        if (minRate != null && minRate.signum() < 0) {
            throw new IllegalArgumentException("Minimum hourly rate cannot be negative.");
        }
        if (maxRate != null && maxRate.signum() < 0) {
            throw new IllegalArgumentException("Maximum hourly rate cannot be negative.");
        }
        if (minRate != null && maxRate != null && minRate.compareTo(maxRate) > 0) {
            throw new IllegalArgumentException("Minimum hourly rate cannot exceed maximum hourly rate.");
        }
        return providerRepository.searchVerifiedProviders(
                normalizedArea, categoryId, minRate, maxRate, available, pageable);
    }

    public List<ServiceProvider> getAvailableProviders() {
        return providerRepository
                .findByAvailableTrueAndVerificationStatus("VERIFIED");
    }

    @Transactional
    public ServiceProvider createProviderProfile(
            User user,
            ServiceProviderRequest request) {

        if (providerRepository.existsByUserId(user.getId())) {
            throw new IllegalStateException(
                    "A provider profile already exists for this user.");
        }

        if (request.getExperienceYears() == null
                || request.getExperienceYears() < 0) {
            throw new IllegalArgumentException(
                    "Experience years must be zero or greater.");
        }

        if (request.getCategoryIds() == null
                || request.getCategoryIds().isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one service category must be selected.");
        }

        Set<ServiceCategory> categories = new HashSet<>();

        for (Long categoryId : request.getCategoryIds()) {
            if (categoryId == null) {
                throw new IllegalArgumentException("Service category ID is required.");
            }
            ServiceCategory category = categoryRepository.findById(categoryId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Service category not found: " + categoryId));

            if (!category.isActive()) {
                throw new IllegalArgumentException(
                        "Service category is inactive: " + categoryId);
            }

            categories.add(category);
        }

        ServiceProvider provider = new ServiceProvider();

        provider.setUser(user);
        provider.setBio(request.getBio());
        provider.setExperienceYears(request.getExperienceYears());
        provider.setServiceArea(request.getServiceArea());
        provider.setHourlyRate(request.getHourlyRate());
        provider.setCategories(categories);

        provider.setAvailable(false);
        provider.setVerificationStatus("PENDING");

        try {
            return providerRepository.saveAndFlush(provider);
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new IllegalStateException(
                    "A provider profile already exists for this user.",
                    exception);
        }
    }

    @Transactional
    public ServiceProvider updateProviderProfile(Long userId, ServiceProviderRequest request) {
        ServiceProvider provider = providerRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Service provider not found for user ID: " + userId));

        if (request.getExperienceYears() == null || request.getExperienceYears() < 0) {
            throw new IllegalArgumentException("Experience years must be zero or greater.");
        }
        if (request.getCategoryIds() == null || request.getCategoryIds().isEmpty()) {
            throw new IllegalArgumentException("At least one service category must be selected.");
        }

        Set<ServiceCategory> categories = new HashSet<>();
        for (Long categoryId : request.getCategoryIds()) {
            if (categoryId == null) {
                throw new IllegalArgumentException("Service category ID is required.");
            }
            ServiceCategory category = categoryRepository.findById(categoryId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Service category not found: " + categoryId));
            if (!category.isActive()) {
                throw new IllegalArgumentException(
                        "Service category is inactive: " + categoryId);
            }

            categories.add(category);
        }

        provider.setBio(request.getBio());
        provider.setExperienceYears(request.getExperienceYears());
        provider.setServiceArea(request.getServiceArea());
        provider.setHourlyRate(request.getHourlyRate());
        provider.setCategories(categories);
        provider.setAvailable(false);
        provider.setVerificationStatus("PENDING");

        return providerRepository.save(provider);
    }

    @Transactional
    public ServiceProvider updateAvailability(Long userId, boolean available) {
        ServiceProvider provider = providerRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Service provider not found for user ID: " + userId));

        if (!"VERIFIED".equals(provider.getVerificationStatus())) {
            throw new IllegalStateException(
                    "Provider profile must be verified before changing availability.");
        }

        provider.setAvailable(available);
        return providerRepository.save(provider);
    }

    public List<ServiceProvider> getPendingProviders() {
        return providerRepository.findByVerificationStatus("PENDING");
    }

    @Transactional
    public ServiceProvider updateVerificationStatus(Long providerId, String verificationStatus) {
        if (!"VERIFIED".equals(verificationStatus) && !"REJECTED".equals(verificationStatus)) {
            throw new IllegalArgumentException("Verification status must be VERIFIED or REJECTED.");
        }

        ServiceProvider provider = providerRepository.findById(providerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Service provider not found with ID: " + providerId));

        provider.setVerificationStatus(verificationStatus);
        if ("REJECTED".equals(verificationStatus)) {
            provider.setAvailable(false);
        }

        return providerRepository.save(provider);
    }

    @Transactional
    public ServiceProvider saveProvider(ServiceProvider provider) {
        return providerRepository.save(provider);
    }

    public boolean providerExistsForUser(Long userId) {
        return providerRepository.existsByUserId(userId);
    }
}
