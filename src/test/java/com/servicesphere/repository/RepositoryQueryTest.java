package com.servicesphere.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Set;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;

@DataJpaTest
class RepositoryQueryTest {

    @Autowired private EntityManager entityManager;
    @Autowired private UserRepository userRepository;
    @Autowired private ServiceCategoryRepository categoryRepository;
    @Autowired private ServiceProviderRepository providerRepository;

    private User providerUser;
    private ServiceCategory cleaning;

    @BeforeEach
    void setUp() {
        providerUser = new User();
        providerUser.setFullName("Repository Test Provider");
        providerUser.setEmail("repository-provider@example.com");
        providerUser.setPassword("hashed-password");
        providerUser.setRole("PROVIDER");
        entityManager.persist(providerUser);

        cleaning = new ServiceCategory("Cleaning", "Home cleaning", null);
        entityManager.persist(cleaning);

        ServiceCategory inactive = new ServiceCategory("Inactive", "Hidden category", null);
        inactive.setActive(false);
        entityManager.persist(inactive);

        ServiceProvider provider = new ServiceProvider();
        provider.setUser(providerUser);
        provider.setBio("Test provider");
        provider.setExperienceYears(4);
        provider.setServiceArea("Guntur");
        provider.setHourlyRate(new BigDecimal("350.00"));
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        provider.setCategories(Set.of(cleaning));
        entityManager.persist(provider);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findsUserByEmail() {
        assertTrue(userRepository.findByEmail("repository-provider@example.com").isPresent());
    }

    @Test
    void checksWhetherEmailExists() {
        assertTrue(userRepository.existsByEmail("repository-provider@example.com"));
        assertFalse(userRepository.existsByEmail("missing@example.com"));
    }

    @Test
    void returnsOnlyActiveCategories() {
        var categories = categoryRepository.findByActiveTrue();

        assertEquals(1, categories.size());
        assertEquals("Cleaning", categories.getFirst().getName());
    }

    @Test
    void findsCategoryWithoutCaseSensitivity() {
        assertEquals("Cleaning",
                categoryRepository.findByNameIgnoreCase("cLeAnInG").orElseThrow().getName());
    }

    @Test
    void checksCategoryNameWithoutCaseSensitivity() {
        assertTrue(categoryRepository.existsByNameIgnoreCase("CLEANING"));
        assertFalse(categoryRepository.existsByNameIgnoreCase("Gardening"));
    }

    @Test
    void findsProviderByUserId() {
        assertEquals("Repository Test Provider",
                providerRepository.findByUserId(providerUser.getId()).orElseThrow()
                        .getUser().getFullName());
    }

    @Test
    void findsProvidersByVerificationStatus() {
        assertEquals(1, providerRepository.findByVerificationStatus("VERIFIED").size());
        assertTrue(providerRepository.findByVerificationStatus("REJECTED").isEmpty());
    }

    @Test
    void findsAvailableVerifiedProvidersOnly() {
        var providers = providerRepository
                .findByAvailableTrueAndVerificationStatus("VERIFIED");

        assertEquals(1, providers.size());
        assertTrue(providers.getFirst().getAvailable());
    }

    @Test
    void checksWhetherAProviderProfileExistsForUser() {
        assertTrue(providerRepository.existsByUserId(providerUser.getId()));
        assertFalse(providerRepository.existsByUserId(-999L));
    }
}
