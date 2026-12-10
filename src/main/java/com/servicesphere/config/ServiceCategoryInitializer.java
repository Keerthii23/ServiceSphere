package com.servicesphere.config;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

@Component
public class ServiceCategoryInitializer implements ApplicationRunner {

    private final ServiceCategoryRepository categoryRepository;

    private static final List<ServiceCategory> DEFAULT_CATEGORIES = List.of(
            new ServiceCategory("Home Cleaning", "Regular and deep home cleaning services.", null),
            new ServiceCategory("Plumbing", "Pipe repairs, leak fixes, and plumbing installation.", null),
            new ServiceCategory("Electrical", "Electrical repairs, fittings, and maintenance.", null),
            new ServiceCategory("Painting", "Interior and exterior painting services.", null),
            new ServiceCategory("Carpentry", "Furniture repairs, fittings, and woodwork.", null),
            new ServiceCategory("Appliance Repair", "Repair and maintenance for household appliances.", null),
            new ServiceCategory("Pest Control", "Home pest inspection and treatment services.", null),
            new ServiceCategory("Gardening", "Garden maintenance and outdoor care.", null)
    );

    public ServiceCategoryInitializer(ServiceCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (ServiceCategory category : DEFAULT_CATEGORIES) {
            if (!categoryRepository.existsByNameIgnoreCase(category.getName())) {
                categoryRepository.save(category);
            }
        }
    }
}
