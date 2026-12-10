package com.servicesphere.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

@Service
@Transactional(readOnly = true)
public class ServiceCategoryService {

    private final ServiceCategoryRepository categoryRepository;

    public ServiceCategoryService(ServiceCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<ServiceCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrue();
    }

    public List<ServiceCategory> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    public ServiceCategory createCategory(String name, String description, String imageUrl) {
        String normalizedName = normalizeName(name);
        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new IllegalStateException("A service category with this name already exists.");
        }
        return categoryRepository.save(new ServiceCategory(
                normalizedName, normalizeOptional(description), normalizeOptional(imageUrl)));
    }

    @Transactional
    public ServiceCategory updateCategory(Long id, String name, String description, String imageUrl) {
        ServiceCategory category = findCategory(id);
        String normalizedName = normalizeName(name);
        categoryRepository.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalStateException("A service category with this name already exists.");
            }
        });
        category.setName(normalizedName);
        category.setDescription(normalizeOptional(description));
        category.setImageUrl(normalizeOptional(imageUrl));
        return categoryRepository.save(category);
    }

    @Transactional
    public ServiceCategory setCategoryActive(Long id, boolean active) {
        ServiceCategory category = findCategory(id);
        category.setActive(active);
        return categoryRepository.save(category);
    }

    private ServiceCategory findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Service category not found: " + id));
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String normalized = name.trim();
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("Category name cannot exceed 100 characters.");
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
