package com.servicesphere.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.ServiceCategoryRequest;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceCategoryService;

@ExtendWith(MockitoExtension.class)
class AdminServiceCategoryControllerTest {
    @Mock private ServiceCategoryService categoryService;
    @Mock private UserRepository userRepository;
    @InjectMocks private AdminServiceCategoryController controller;

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@example.com", "token"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listsCategoriesForAdmin() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        List<ServiceCategory> categories = List.of(new ServiceCategory("Cleaning", null, null));
        when(categoryService.getAllCategories()).thenReturn(categories);

        var response = controller.getAllCategories();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(categories, response.getBody());
    }

    @Test
    void createsCategoryForAdmin() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        ServiceCategory created = new ServiceCategory("Plumbing", "Repairs", null);
        when(categoryService.createCategory("Plumbing", "Repairs", null)).thenReturn(created);
        ServiceCategoryRequest request = request("Plumbing", "Repairs", null);

        var response = controller.createCategory(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(created, response.getBody());
    }

    @Test
    void updatesCategoryForAdmin() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        ServiceCategory updated = new ServiceCategory("Electrical", "Repairs", null);
        when(categoryService.updateCategory(4L, "Electrical", "Repairs", null)).thenReturn(updated);

        var response = controller.updateCategory(4L, request("Electrical", "Repairs", null));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(updated, response.getBody());
    }

    @Test
    void changesCategoryStatusForAdmin() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        ServiceCategory category = new ServiceCategory("Cleaning", null, null);
        when(categoryService.setCategoryActive(2L, false)).thenReturn(category);

        var response = controller.setCategoryStatus(2L, false);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(categoryService).setCategoryActive(2L, false);
    }

    @Test
    void forbidsNonAdminFromManagingCategories() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("CUSTOMER")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getAllCategories());

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(categoryService);
    }

    @Test
    void returnsNotFoundWhenAuthenticatedUserDoesNotExist() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getAllCategories());

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(categoryService);
    }

    @Test
    void mapsDuplicateCategoryToConflict() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        when(categoryService.createCategory("Cleaning", null, null))
                .thenThrow(new IllegalStateException("Duplicate category"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.createCategory(request("Cleaning", null, null)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    private User user(String role) {
        User user = new User();
        user.setRole(role);
        return user;
    }

    private ServiceCategoryRequest request(String name, String description, String imageUrl) {
        ServiceCategoryRequest request = new ServiceCategoryRequest();
        request.setName(name);
        request.setDescription(description);
        request.setImageUrl(imageUrl);
        return request;
    }
}
