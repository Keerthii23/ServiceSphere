package com.servicesphere.controller;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.ServiceProviderRequest;
import com.servicesphere.dto.ServiceProviderResponse;
import com.servicesphere.dto.UpdateProviderAvailabilityRequest;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.mapper.ServiceProviderMapper;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceProviderService;

@ExtendWith(MockitoExtension.class)
class ServiceProviderControllerTest {
    @Mock private ServiceProviderService providerService;
    @Mock private ServiceProviderMapper providerMapper;
    @Mock private UserRepository userRepository;
    @InjectMocks private ServiceProviderController controller;

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("provider@example.com", "token"));
    }

    @AfterEach
    void clearSecurityContext() { SecurityContextHolder.clearContext(); }

    @Test
    void returnsVerifiedProvidersAsResponseDtos() {
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(providerService.getVerifiedProviders()).thenReturn(List.of(provider));
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.getVerifiedProviders();

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(List.of(expected), result.getBody());
    }

    @Test
    void returnsAvailableProvidersAsResponseDtos() {
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(providerService.getAvailableProviders()).thenReturn(List.of(provider));
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.getAvailableProviders();

        assertEquals(List.of(expected), result.getBody());
    }

    @Test
    void returnsProviderById() {
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(providerService.getProviderById(7L)).thenReturn(provider);
        when(provider.getVerificationStatus()).thenReturn("VERIFIED");
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.getProviderById(7L);

        assertEquals(expected, result.getBody());
        verify(providerService).getProviderById(7L);
    }

    @Test
    void returnsCurrentProvidersOwnProfile() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(true);
        when(providerService.getProviderByUserId(12L)).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.getMyProviderProfile();

        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsNotFoundWhenProviderHasNoProfile() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getMyProviderProfile());

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(providerService, never()).getProviderByUserId(anyLong());
        verifyNoInteractions(providerMapper);
    }

    @Test
    void deniesCustomerAccessToProviderProfile() {
        User customer = providerUser();
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(customer));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getMyProviderProfile());

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void returnsNotFoundWhenAuthenticatedUserDoesNotExist() {
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getMyProviderProfile());

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void updatesCurrentProvidersOwnProfileAndReturnsPendingReviewState() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        ServiceProviderRequest request = new ServiceProviderRequest();
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(true);
        when(providerService.updateProviderProfile(12L, request)).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.updateMyProviderProfile(request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(expected, result.getBody());
    }

    @Test
    void deniesCustomerFromUpdatingProviderProfile() {
        User customer = providerUser();
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(customer));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void returnsNotFoundWhenProviderProfileDoesNotExistForUpdate() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(providerService, never()).updateProviderProfile(anyLong(), any());
    }

    @Test
    void updatesAvailabilityForAuthenticatedProvider() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(true);
        when(providerService.updateAvailability(12L, true)).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.updateMyAvailability(new UpdateProviderAvailabilityRequest(true));

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(expected, result.getBody());
    }

    @Test
    void deniesCustomerFromChangingProviderAvailability() {
        User customer = providerUser();
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(customer));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyAvailability(new UpdateProviderAvailabilityRequest(true)));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void returnsConflictWhenProviderIsNotVerified() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(true);
        when(providerService.updateAvailability(12L, true))
                .thenThrow(new IllegalStateException("Provider profile must be verified first."));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyAvailability(new UpdateProviderAvailabilityRequest(true)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void createsProfileForAuthenticatedProvider() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        ServiceProviderRequest request = new ServiceProviderRequest();
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.createProviderProfile(user, request)).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.createProviderProfile(request);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertEquals(expected, result.getBody());
    }

    @Test
    void returnsConflictWhenProviderProfileAlreadyExists() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.createProviderProfile(eq(user), any(ServiceProviderRequest.class)))
                .thenThrow(new IllegalStateException("A provider profile already exists for this user."));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.createProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(providerMapper);
    }

    @Test
    void deniesCustomerFromCreatingProviderProfile() {
        User customer = providerUser();
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(customer));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.createProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void mapsInvalidProfileUpdatesToBadRequest() {
        User user = providerUser();
        when(user.getRole()).thenReturn("PROVIDER");
        when(user.getId()).thenReturn(12L);
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(providerService.providerExistsForUser(12L)).thenReturn(true);
        when(providerService.updateProviderProfile(eq(12L), any(ServiceProviderRequest.class)))
                .thenThrow(new IllegalArgumentException("Hourly rate must be positive."));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("Hourly rate must be positive.", error.getReason());
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExistDuringProfileUpdate() {
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExistDuringAvailabilityUpdate() {
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateMyAvailability(new UpdateProviderAvailabilityRequest(true)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExistDuringProfileCreation() {
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.createProviderProfile(new ServiceProviderRequest()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void hidesUnverifiedProviderDetailsFromAuthenticatedCallers() {
        ServiceProvider provider = mock(ServiceProvider.class);
        when(providerService.getProviderById(9L)).thenReturn(provider);
        when(provider.getVerificationStatus()).thenReturn("PENDING");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getProviderById(9L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerMapper);
    }

    @Test
    void hidesRejectedProviderDetailsFromAuthenticatedCallers() {
        ServiceProvider provider = mock(ServiceProvider.class);
        when(providerService.getProviderById(10L)).thenReturn(provider);
        when(provider.getVerificationStatus()).thenReturn("REJECTED");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getProviderById(10L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerMapper);
    }

    private User providerUser() {
        return mock(User.class);
    }

    private ServiceProviderResponse response() {
        return new ServiceProviderResponse(7L, 12L, "Service Provider", "Experienced professional",
                5, "Guntur", new java.math.BigDecimal("300.00"), true, "VERIFIED",
                Set.of("Cleaning"), java.time.LocalDateTime.now());
    }
}
