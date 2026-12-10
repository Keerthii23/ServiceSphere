package com.servicesphere.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ServiceCategoryTest {

    @Test
    void defaultCategoryStartsActiveWithUnsetOptionalFields() {
        ServiceCategory category = new ServiceCategory();

        assertTrue(category.isActive());
        assertNull(category.getId());
        assertNull(category.getName());
        assertNull(category.getDescription());
        assertNull(category.getImageUrl());
    }

    @Test
    void namedCategoryRetainsItsDetailsAndStartsActive() {
        ServiceCategory category = new ServiceCategory("Cleaning", "Home cleaning", "/images/cleaning.png");

        assertEquals("Cleaning", category.getName());
        assertEquals("Home cleaning", category.getDescription());
        assertEquals("/images/cleaning.png", category.getImageUrl());
        assertTrue(category.isActive());
    }

    @Test
    void categoryCanBeDeactivatedAndReactivated() {
        ServiceCategory category = new ServiceCategory("Plumbing", "Repairs", null);

        category.setActive(false);
        assertFalse(category.isActive());

        category.setActive(true);
        assertTrue(category.isActive());
    }
}
