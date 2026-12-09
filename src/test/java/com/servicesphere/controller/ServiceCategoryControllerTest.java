package com.servicesphere.controller;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.service.ServiceCategoryService;

@ExtendWith(MockitoExtension.class)
class ServiceCategoryControllerTest {

    @Mock private ServiceCategoryService categoryService;
    @InjectMocks private ServiceCategoryController controller;

    @Test
    void returnsActiveCategoriesFromService() {
        List<ServiceCategory> categories = List.of(
                new ServiceCategory("Cleaning", "Home cleaning", null),
                new ServiceCategory("Electrical", "Electrical work", null));
        when(categoryService.getActiveCategories()).thenReturn(categories);

        var response = controller.getActiveCategories();

        assertSame(categories, response.getBody());
        assertSame(org.springframework.http.HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void returnsEmptyListWhenNoActiveCategoriesExist() {
        when(categoryService.getActiveCategories()).thenReturn(List.of());

        var response = controller.getActiveCategories();

        assertSame(List.of(), response.getBody());
    }
}
