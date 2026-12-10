package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.servicesphere.dto.ServiceProviderRequest;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;

@ExtendWith(MockitoExtension.class)
class ServiceProviderServiceTest {

    @Mock private ServiceProviderRepository providerRepository;
    @Mock private ServiceCategoryRepository categoryRepository;
    @InjectMocks private ServiceProviderService providerService;

    private User providerUser;
    private ServiceCategory plumbing;
    private ServiceProviderRequest request;

    @BeforeEach
    void setUp() {
        providerUser = new User();
        providerUser.setEmail("provider@example.com");
        providerUser.setRole("PROVIDER");
        plumbing = new ServiceCategory("Plumbing", "Plumbing services", null);
        plumbing.setId(10L);
        request = new ServiceProviderRequest();
        request.setBio("Experienced plumber");
        request.setExperienceYears(5);
        request.setServiceArea("Guntur");
        request.setHourlyRate(new BigDecimal("450.00"));
        request.setCategoryIds(Set.of(10L));
    }

    @Test
    void getAllProvidersReturnsRepositoryResults() {
        List<ServiceProvider> expected = List.of(new ServiceProvider());
        when(providerRepository.findAll()).thenReturn(expected);

        assertSame(expected, providerService.getAllProviders());
    }

    @Test
    void getProviderByIdReturnsMatchingProvider() {
        ServiceProvider expected = new ServiceProvider();
        when(providerRepository.findById(4L)).thenReturn(Optional.of(expected));

        assertSame(expected, providerService.getProviderById(4L));
    }

    @Test
    void getProviderByIdThrowsWhenProviderDoesNotExist() {
        when(providerRepository.findById(404L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> providerService.getProviderById(404L));

        assertTrue(error.getMessage().contains("404"));
    }

    @Test
    void getProviderByUserIdReturnsMatchingProvider() {
        ServiceProvider expected = new ServiceProvider();
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(expected));

        assertSame(expected, providerService.getProviderByUserId(8L));
    }

    @Test
    void getProviderByUserIdThrowsWhenProfileIsMissing() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.getProviderByUserId(8L));
    }

    @Test
    void getVerifiedProvidersUsesVerifiedStatusQuery() {
        List<ServiceProvider> expected = List.of(new ServiceProvider());
        when(providerRepository.findByVerificationStatus("VERIFIED")).thenReturn(expected);

        assertSame(expected, providerService.getVerifiedProviders());
        verify(providerRepository).findByVerificationStatus("VERIFIED");
    }

    @Test
    void getAvailableProvidersRequiresAvailabilityAndVerification() {
        List<ServiceProvider> expected = List.of(new ServiceProvider());
        when(providerRepository.findByAvailableTrueAndVerificationStatus("VERIFIED"))
                .thenReturn(expected);

        assertSame(expected, providerService.getAvailableProviders());
        verify(providerRepository).findByAvailableTrueAndVerificationStatus("VERIFIED");
    }

    @Test
    void createProfileRejectsUserWithExistingProfile() {
        when(providerRepository.existsByUserId(null)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void createProfileRejectsMissingExperience() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        request.setExperienceYears(null);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        verifyNoInteractions(categoryRepository);
    }

    @Test
    void createProfileRejectsNegativeExperience() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        request.setExperienceYears(-1);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        verifyNoInteractions(categoryRepository);
    }

    @Test
    void createProfileRejectsNullCategorySelection() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        request.setCategoryIds(null);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));
    }

    @Test
    void createProfileRejectsEmptyCategorySelection() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        request.setCategoryIds(Set.of());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));
    }

    @Test
    void createProfileRejectsInactiveCategory() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        plumbing.setActive(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(plumbing));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        assertTrue(error.getMessage().contains("inactive"));
        verify(providerRepository, never()).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void createProfileRejectsNullCategoryIdentifier() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        request.setCategoryIds(new java.util.HashSet<>(java.util.Arrays.asList((Long) null)));

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void createProfileRejectsUnknownCategory() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        verify(providerRepository, never()).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void createProfileReturnsConflictWhenConcurrentInsertViolatesUniqueUserConstraint() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(plumbing));
        when(providerRepository.saveAndFlush(any(ServiceProvider.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "Duplicate provider user"));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> providerService.createProviderProfile(providerUser, request));

        assertTrue(error.getMessage().contains("already exists"));
        verify(providerRepository).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void createProfilePersistsDetailsAndStartsPendingAndUnavailable() {
        when(providerRepository.existsByUserId(null)).thenReturn(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(plumbing));
        when(providerRepository.saveAndFlush(any(ServiceProvider.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ServiceProvider saved = providerService.createProviderProfile(providerUser, request);

        assertSame(providerUser, saved.getUser());
        assertEquals("Experienced plumber", saved.getBio());
        assertEquals(5, saved.getExperienceYears());
        assertEquals("Guntur", saved.getServiceArea());
        assertEquals(new BigDecimal("450.00"), saved.getHourlyRate());
        assertEquals(Set.of(plumbing), saved.getCategories());
        assertFalse(saved.getAvailable());
        assertEquals("PENDING", saved.getVerificationStatus());
        verify(providerRepository).saveAndFlush(any(ServiceProvider.class));
    }

    @Test
    void updateProfileResetsVerificationAndAvailability() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        provider.setBio("Old bio");
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(provider));
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(plumbing));
        when(providerRepository.save(provider)).thenReturn(provider);

        ServiceProvider updated = providerService.updateProviderProfile(8L, request);

        assertSame(provider, updated);
        assertEquals("Experienced plumber", updated.getBio());
        assertEquals(5, updated.getExperienceYears());
        assertEquals("Guntur", updated.getServiceArea());
        assertEquals(new BigDecimal("450.00"), updated.getHourlyRate());
        assertEquals(Set.of(plumbing), updated.getCategories());
        assertEquals("PENDING", updated.getVerificationStatus());
        assertFalse(updated.getAvailable());
        verify(providerRepository).save(provider);
    }

    @Test
    void updateProfileRejectsMissingExperience() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        request.setExperienceYears(null);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));
        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsNegativeExperience() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        request.setExperienceYears(-1);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));
        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsNullCategorySelection() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        request.setCategoryIds(null);

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));
        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsEmptyCategorySelection() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        request.setCategoryIds(Set.of());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));
        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsMissingProvider() {
        when(providerRepository.findByUserId(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(404L, request));
        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsInactiveCategory() {
        ServiceProvider provider = new ServiceProvider();
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(provider));
        plumbing.setActive(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(plumbing));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));

        assertTrue(error.getMessage().contains("inactive"));
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsNullCategoryIdentifier() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        request.setCategoryIds(new java.util.HashSet<>(java.util.Arrays.asList((Long) null)));

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));

        verifyNoInteractions(categoryRepository);
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateProfileRejectsUnknownCategory() {
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(new ServiceProvider()));
        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateProviderProfile(8L, request));
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateAvailabilityEnablesVerifiedProvider() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(false);
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(provider));
        when(providerRepository.save(provider)).thenReturn(provider);

        ServiceProvider updated = providerService.updateAvailability(8L, true);

        assertSame(provider, updated);
        assertTrue(updated.getAvailable());
        verify(providerRepository).save(provider);
    }

    @Test
    void updateAvailabilityDisablesVerifiedProvider() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(provider));
        when(providerRepository.save(provider)).thenReturn(provider);

        ServiceProvider updated = providerService.updateAvailability(8L, false);

        assertFalse(updated.getAvailable());
        verify(providerRepository).save(provider);
    }

    @Test
    void updateAvailabilityRejectsUnverifiedProvider() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("PENDING");
        when(providerRepository.findByUserId(8L)).thenReturn(Optional.of(provider));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> providerService.updateAvailability(8L, true));

        assertTrue(error.getMessage().contains("verified"));
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void updateAvailabilityRejectsMissingProfile() {
        when(providerRepository.findByUserId(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateAvailability(404L, true));

        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void getPendingProvidersReturnsOnlyPendingProfiles() {
        List<ServiceProvider> expected = List.of(new ServiceProvider());
        when(providerRepository.findByVerificationStatus("PENDING")).thenReturn(expected);

        assertSame(expected, providerService.getPendingProviders());
        verify(providerRepository).findByVerificationStatus("PENDING");
    }

    @Test
    void updateVerificationStatusApprovesProfileWithoutActivatingIt() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("PENDING");
        provider.setAvailable(false);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(providerRepository.save(provider)).thenReturn(provider);

        ServiceProvider updated = providerService.updateVerificationStatus(7L, "VERIFIED");

        assertEquals("VERIFIED", updated.getVerificationStatus());
        assertFalse(updated.getAvailable());
        verify(providerRepository).save(provider);
    }

    @Test
    void updateVerificationStatusRejectsProfileAndDisablesIt() {
        ServiceProvider provider = new ServiceProvider();
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(providerRepository.save(provider)).thenReturn(provider);

        ServiceProvider updated = providerService.updateVerificationStatus(7L, "REJECTED");

        assertEquals("REJECTED", updated.getVerificationStatus());
        assertFalse(updated.getAvailable());
        verify(providerRepository).save(provider);
    }

    @Test
    void updateVerificationStatusRejectsUnknownStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateVerificationStatus(7L, "PENDING"));
        verifyNoInteractions(providerRepository);
    }

    @Test
    void updateVerificationStatusRejectsMissingProvider() {
        when(providerRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> providerService.updateVerificationStatus(404L, "VERIFIED"));
        verify(providerRepository, never()).save(any(ServiceProvider.class));
    }

    @Test
    void providerExistsForUserDelegatesToRepository() {
        when(providerRepository.existsByUserId(15L)).thenReturn(true);

        assertTrue(providerService.providerExistsForUser(15L));
        verify(providerRepository).existsByUserId(15L);
    }

    @Test
    void saveProviderDelegatesToRepository() {
        ServiceProvider provider = new ServiceProvider();
        when(providerRepository.save(provider)).thenReturn(provider);

        assertSame(provider, providerService.saveProvider(provider));
    }
}
