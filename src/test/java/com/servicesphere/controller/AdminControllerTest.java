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

import com.servicesphere.dto.ServiceProviderResponse;
import com.servicesphere.dto.UpdateProviderVerificationRequest;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.mapper.ServiceProviderMapper;
import com.servicesphere.repository.UserRepository;
import com.servicesphere.service.ServiceProviderService;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {
    @Mock private ServiceProviderService providerService;
    @Mock private ServiceProviderMapper providerMapper;
    @Mock private UserRepository userRepository;
    @InjectMocks private AdminController controller;

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@example.com", "token"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listsPendingProvidersForAdmin() {
        User admin = user("ADMIN");
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(providerService.getPendingProviders()).thenReturn(List.of(provider));
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.getPendingProviders();

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(List.of(expected), result.getBody());
    }

    @Test
    void deniesNonAdminFromListingPendingProviders() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("PROVIDER")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getPendingProviders());

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void approvesProviderProfile() {
        User admin = user("ADMIN");
        ServiceProvider provider = mock(ServiceProvider.class);
        ServiceProviderResponse expected = response();
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(providerService.updateVerificationStatus(7L, "VERIFIED")).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(expected);

        var result = controller.updateProviderVerification(
                7L, new UpdateProviderVerificationRequest("VERIFIED"));

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(expected, result.getBody());
    }

    @Test
    void rejectsProviderProfile() {
        User admin = user("ADMIN");
        ServiceProvider provider = mock(ServiceProvider.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(providerService.updateVerificationStatus(7L, "REJECTED")).thenReturn(provider);
        when(providerMapper.toResponse(provider)).thenReturn(response());

        var result = controller.updateProviderVerification(
                7L, new UpdateProviderVerificationRequest("REJECTED"));

        assertEquals(HttpStatus.OK, result.getStatusCode());
        verify(providerService).updateVerificationStatus(7L, "REJECTED");
    }

    @Test
    void returnsNotFoundForUnknownProvider() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("ADMIN")));
        when(providerService.updateVerificationStatus(404L, "VERIFIED"))
                .thenThrow(new IllegalArgumentException("Provider not found"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateProviderVerification(
                        404L, new UpdateProviderVerificationRequest("VERIFIED")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void returnsNotFoundWhenAuthenticatedAdminAccountIsMissingFromRepository() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getPendingProviders());

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void checksAdminAccountBeforeChangingProviderVerification() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateProviderVerification(
                        7L, new UpdateProviderVerificationRequest("VERIFIED")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(providerService, providerMapper);
    }

    @Test
    void deniesNonAdminFromChangingProviderVerification() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user("PROVIDER")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.updateProviderVerification(
                        7L, new UpdateProviderVerificationRequest("VERIFIED")));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(userRepository).findByEmail("admin@example.com");
        verifyNoInteractions(providerService, providerMapper);
    }

    private User user(String role) {
        User user = new User();
        user.setRole(role);
        return user;
    }

    private ServiceProviderResponse response() {
        return new ServiceProviderResponse(7L, 12L, "Service Provider", "Experienced professional",
                5, "Guntur", new java.math.BigDecimal("300.00"), false, "PENDING",
                Set.of("Cleaning"), java.time.LocalDateTime.now());
    }
}
