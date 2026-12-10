package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

@ExtendWith(MockitoExtension.class)
class ServiceCategoryManagementTest {
    @Mock private ServiceCategoryRepository repository;
    @InjectMocks private ServiceCategoryService service;

    @Test
    void createsCategoryAfterTrimmingInput() {
        when(repository.existsByNameIgnoreCase("Plumbing")).thenReturn(false);
        when(repository.save(any(ServiceCategory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ServiceCategory result = service.createCategory(" Plumbing ", " Repairs ", " ");

        assertEquals("Plumbing", result.getName());
        assertEquals("Repairs", result.getDescription());
        assertNull(result.getImageUrl());
        assertTrue(result.isActive());
    }

    @Test
    void rejectsDuplicateCategoryNamesIgnoringCase() {
        when(repository.existsByNameIgnoreCase("plumbing")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.createCategory("plumbing", null, null));
        verify(repository, never()).save(any());
    }

    @Test
    void updatesExistingCategoryAndAllowsItsCurrentName() {
        ServiceCategory category = new ServiceCategory("Plumbing", "Old", null);
        category.setId(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(category));
        when(repository.findByNameIgnoreCase("Plumbing")).thenReturn(Optional.of(category));
        when(repository.save(category)).thenReturn(category);

        ServiceCategory result = service.updateCategory(3L, "Plumbing", "New", null);

        assertEquals("New", result.getDescription());
    }

    @Test
    void deactivatesCategoryWithoutDeletingIt() {
        ServiceCategory category = new ServiceCategory("Cleaning", null, null);
        category.setId(5L);
        when(repository.findById(5L)).thenReturn(Optional.of(category));
        when(repository.save(category)).thenReturn(category);

        ServiceCategory result = service.setCategoryActive(5L, false);

        assertFalse(result.isActive());
        verify(repository, never()).delete(any());
    }

    @Test
    void reportsMissingCategory() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.setCategoryActive(99L, false));
    }
}
