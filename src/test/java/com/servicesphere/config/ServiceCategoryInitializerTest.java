package com.servicesphere.config;

import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

class ServiceCategoryInitializerTest {

    private final ServiceCategoryRepository categoryRepository =
            mock(ServiceCategoryRepository.class);

    @Test
    void insertsDefaultCategoriesWhenDatabaseIsEmpty() {
        when(categoryRepository.existsByNameIgnoreCase(anyString())).thenReturn(false);
        when(categoryRepository.save(any(ServiceCategory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        new ServiceCategoryInitializer(categoryRepository).run(null);

        var captor = org.mockito.ArgumentCaptor.forClass(ServiceCategory.class);
        verify(categoryRepository, times(8)).save(captor.capture());
        List<String> names = captor.getAllValues().stream()
                .map(ServiceCategory::getName)
                .toList();
        org.junit.jupiter.api.Assertions.assertTrue(names.contains("Home Cleaning"));
        org.junit.jupiter.api.Assertions.assertTrue(names.contains("Plumbing"));
        org.junit.jupiter.api.Assertions.assertTrue(names.contains("Electrical"));
        org.junit.jupiter.api.Assertions.assertTrue(names.contains("Gardening"));
    }

    @Test
    void doesNotDuplicateCategoriesThatAlreadyExist() {
        when(categoryRepository.existsByNameIgnoreCase(anyString())).thenReturn(true);

        new ServiceCategoryInitializer(categoryRepository).run(null);

        verify(categoryRepository, never()).save(any(ServiceCategory.class));
        verify(categoryRepository, times(8)).existsByNameIgnoreCase(anyString());
    }

    @Test
    void insertsOnlyMissingCategories() {
        when(categoryRepository.existsByNameIgnoreCase("Home Cleaning")).thenReturn(true);
        when(categoryRepository.existsByNameIgnoreCase(anyString())).thenReturn(false);
        when(categoryRepository.existsByNameIgnoreCase("Home Cleaning")).thenReturn(true);

        new ServiceCategoryInitializer(categoryRepository).run(null);

        verify(categoryRepository, times(7)).save(any(ServiceCategory.class));
    }
}
