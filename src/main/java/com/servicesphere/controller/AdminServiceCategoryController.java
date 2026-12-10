package com.servicesphere.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.ServiceCategoryRequest;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceCategoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/categories")
public class AdminServiceCategoryController {

    private final ServiceCategoryService categoryService;
    private final UserRepository userRepository;

    public AdminServiceCategoryController(
            ServiceCategoryService categoryService, UserRepository userRepository) {
        this.categoryService = categoryService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<ServiceCategory>> getAllCategories() {
        requireAdmin();
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @PostMapping
    public ResponseEntity<ServiceCategory> createCategory(
            @Valid @RequestBody ServiceCategoryRequest request) {
        requireAdmin();
        try {
            ServiceCategory created = categoryService.createCategory(
                    request.getName(), request.getDescription(), request.getImageUrl());
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<ServiceCategory> updateCategory(
            @PathVariable Long categoryId, @Valid @RequestBody ServiceCategoryRequest request) {
        requireAdmin();
        try {
            return ResponseEntity.ok(categoryService.updateCategory(
                    categoryId, request.getName(), request.getDescription(), request.getImageUrl()));
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            HttpStatus status = exception.getMessage() != null
                    && exception.getMessage().startsWith("Service category not found")
                    ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
            throw new ResponseStatusException(status, exception.getMessage(), exception);
        }
    }

    @PatchMapping("/{categoryId}/status")
    public ResponseEntity<ServiceCategory> setCategoryStatus(
            @PathVariable Long categoryId, @RequestParam boolean active) {
        requireAdmin();
        try {
            return ResponseEntity.ok(categoryService.setCategoryActive(categoryId, active));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        }
    }

    private User requireAdmin() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only administrators can manage service categories.");
        }
        return user;
    }
}
