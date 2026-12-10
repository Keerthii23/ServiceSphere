package com.servicesphere.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;

class AdminAccountInitializerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    @Test
    void skipsProvisioningWhenCredentialsAreNotConfigured() {
        AdminAccountInitializer initializer = initializer("", "");

        initializer.run(null);

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void skipsProvisioningWhenCredentialsAreNull() {
        AdminAccountInitializer initializer = initializer(null, null, null);

        initializer.run(null);

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void rejectsPartialAdministratorConfiguration() {
        AdminAccountInitializer initializer = initializer("admin@example.com", "");

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void rejectsConfigurationWithPasswordButNoEmail() {
        AdminAccountInitializer initializer = initializer(null, "secure-admin-password", null);

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void requiresStrongInitialAdministratorPassword() {
        AdminAccountInitializer initializer = initializer("admin@example.com", "short-pass");

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void createsInitialAdministratorWithEncodedPassword() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secure-admin-password")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AdminAccountInitializer initializer = initializer(" ADMIN@EXAMPLE.COM ", "secure-admin-password");

        initializer.run(null);

        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ADMIN", captor.getValue().getRole());
        assertEquals("admin@example.com", captor.getValue().getEmail());
        assertEquals("encoded-password", captor.getValue().getPassword());
        assertEquals("ServiceSphere Admin", captor.getValue().getFullName());
    }

    @Test
    void usesDefaultFullNameWhenConfiguredNameIsNull() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secure-admin-password")).thenReturn("encoded-password");
        AdminAccountInitializer initializer = initializer(
                "admin@example.com", "secure-admin-password", null);

        initializer.run(null);

        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ServiceSphere Admin", captor.getValue().getFullName());
    }

    @Test
    void usesDefaultFullNameWhenConfiguredNameIsBlank() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secure-admin-password")).thenReturn("encoded-password");
        AdminAccountInitializer initializer = initializer(
                "admin@example.com", "secure-admin-password", "   ");

        initializer.run(null);

        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ServiceSphere Admin", captor.getValue().getFullName());
    }

    @Test
    void trimsConfiguredFullName() {
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secure-admin-password")).thenReturn("encoded-password");
        AdminAccountInitializer initializer = initializer(
                "admin@example.com", "secure-admin-password", "  Platform Admin  ");

        initializer.run(null);

        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("Platform Admin", captor.getValue().getFullName());
    }

    @Test
    void doesNotOverwriteExistingAdministrator() {
        User existing = new User();
        existing.setRole("ADMIN");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existing));
        AdminAccountInitializer initializer = initializer("admin@example.com", "secure-admin-password");

        initializer.run(null);

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void refusesToPromoteAnExistingNonAdminAccount() {
        User existing = new User();
        existing.setRole("CUSTOMER");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existing));
        AdminAccountInitializer initializer = initializer("admin@example.com", "secure-admin-password");

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verify(userRepository, never()).save(any(User.class));
    }

    private AdminAccountInitializer initializer(String email, String password) {
        return initializer(email, password, "ServiceSphere Admin");
    }

    private AdminAccountInitializer initializer(String email, String password, String fullName) {
        return new AdminAccountInitializer(
                userRepository, passwordEncoder, email, password, fullName);
    }
}
