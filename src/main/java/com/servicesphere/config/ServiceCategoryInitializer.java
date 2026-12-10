package com.servicesphere.config;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.repository.ServiceCategoryRepository;

@Component
public class ServiceCategoryInitializer implements ApplicationRunner {

    private record DefaultCategory(String name, String description) {}

    private static final List<DefaultCategory> DEFAULT_CATEGORIES = List.of(
            new DefaultCategory("Home Cleaning", "Regular and deep home cleaning services."),
            new DefaultCategory("Plumbing", "Pipe repairs, leak fixes, and plumbing installation."),
            new DefaultCategory("Electrical", "Electrical repairs, fittings, and maintenance."),
            new DefaultCategory("Painting", "Interior and exterior painting services."),
            new DefaultCategory("Carpentry", "Furniture repairs, fittings, and woodwork."),
            new DefaultCategory("Appliance Repair", "Repair and maintenance for household appliances."),
            new DefaultCategory("Pest Control", "Home pest inspection and treatment services."),
            new DefaultCategory("Gardening", "Garden maintenance and outdoor care.")
    );

    private final ServiceCategoryRepository categoryRepository;

    public ServiceCategoryInitializer(ServiceCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (DefaultCategory seed : DEFAULT_CATEGORIES) {
            if (!categoryRepository.existsByNameIgnoreCase(seed.name())) {
                categoryRepository.save(new ServiceCategory(
                        seed.name(), seed.description(), null));
            }
        }
    }
}
