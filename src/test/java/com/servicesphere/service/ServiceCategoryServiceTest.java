package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

@ExtendWith(MockitoExtension.class)
class ServiceCategoryServiceTest {

    @Mock private ServiceCategoryRepository categoryRepository;
    @InjectMocks private ServiceCategoryService categoryService;

    @Test
    void returnsOnlyCategoriesSelectedByActiveQuery() {
        List<ServiceCategory> active = List.of(
                new ServiceCategory("Cleaning", "Home cleaning", null),
                new ServiceCategory("Electrical", "Electrical repairs", null));
        when(categoryRepository.findByActiveTrue()).thenReturn(active);

        assertSame(active, categoryService.getActiveCategories());
    }
}
