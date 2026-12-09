package com.servicesphere.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;

class ServiceProviderMapperTest {

    private final ServiceProviderMapper mapper = new ServiceProviderMapper();

    @Test
    void mapsProviderAndUserDetailsToResponse() {
        User user = new User();
        user.setFullName("Asha Provider");
        user.setRole("PROVIDER");

        ServiceCategory cleaning = new ServiceCategory("Cleaning", "Cleaning", null);
        ServiceCategory plumbing = new ServiceCategory("Plumbing", "Plumbing", null);

        ServiceProvider provider = new ServiceProvider();
        provider.setUser(user);
        provider.setBio("Experienced home-service professional");
        provider.setExperienceYears(8);
        provider.setServiceArea("Guntur");
        provider.setHourlyRate(new BigDecimal("500.00"));
        provider.setAvailable(true);
        provider.setVerificationStatus("VERIFIED");
        provider.setCategories(Set.of(cleaning, plumbing));

        var response = mapper.toResponse(provider);

        assertNull(response.getId());
        assertEquals("Asha Provider", response.getFullName());
        assertEquals("Experienced home-service professional", response.getBio());
        assertEquals(8, response.getExperienceYears());
        assertEquals("Guntur", response.getServiceArea());
        assertEquals(new BigDecimal("500.00"), response.getHourlyRate());
        assertTrue(response.isAvailable());
        assertEquals("VERIFIED", response.getVerificationStatus());
        assertEquals(Set.of("Cleaning", "Plumbing"), response.getCategories());
    }

    @Test
    void mapsEmptyCategorySetToEmptyResponseSet() {
        User user = new User();
        user.setFullName("New Provider");
        ServiceProvider provider = new ServiceProvider();
        provider.setUser(user);
        provider.setCategories(Set.of());

        assertTrue(mapper.toResponse(provider).getCategories().isEmpty());
    }
}
