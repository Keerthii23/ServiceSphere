package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.servicesphere.dto.LoginRequest;
import com.servicesphere.dto.LoginResponse;
import com.servicesphere.dto.RegisterRequest;
import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @InjectMocks private UserService userService;
    private RegisterRequest registration;

    @BeforeEach
    void setUp() {
        registration = new RegisterRequest();
        registration.setFullName("  Test Customer  ");
        registration.setEmail("  CUSTOMER@EXAMPLE.COM ");
        registration.setPassword("Password123");
        registration.setPhone("9876543210");
    }

    @Test
    void registerNormalizesEmailAndNameAndHashesPassword() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User saved = userService.registerUser(registration);

        assertEquals("Test Customer", saved.getFullName());
        assertEquals("customer@example.com", saved.getEmail());
        assertEquals("encoded-password", saved.getPassword());
        assertEquals("CUSTOMER", saved.getRole());
        verify(passwordEncoder).encode("Password123");
        verify(userRepository).saveAndFlush(saved);
    }

    @Test
    void registerChecksNormalizedEmailForDuplicates() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(true);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser(registration));
        assertEquals("Email is already registered", error.getMessage());
        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registerReturnsDuplicateEmailErrorWhenUniqueConstraintWinsRace() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "Duplicate email"));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser(registration));

        assertEquals("Email is already registered", error.getMessage());
        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void registerPersistsPhoneNumber() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
        assertEquals("9876543210", userService.registerUser(registration).getPhone());
    }

    @Test
    void registerAlwaysAssignsCustomerRole() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
        assertEquals("CUSTOMER", userService.registerUser(registration).getRole());
    }

    @Test
    void providerRegistrationAssignsProviderRoleAndHashesPassword() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User saved = userService.registerProviderUser(registration);

        assertEquals("PROVIDER", saved.getRole());
        assertEquals("encoded-password", saved.getPassword());
        assertEquals("customer@example.com", saved.getEmail());
    }

    @Test
    void providerRegistrationRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> userService.registerProviderUser(registration));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void providerRegistrationDoesNotChangeCustomerRegistrationRole() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));

        assertEquals("CUSTOMER", userService.registerUser(registration).getRole());
    }

    @Test
    void loginReturnsBearerTokenForValidCredentials() {
        User user = user("customer@example.com", "encoded-password");
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "encoded-password")).thenReturn(true);
        when(jwtService.generateToken("customer@example.com")).thenReturn("jwt-token");

        LoginResponse response = userService.loginUser(
                new LoginRequest(" CUSTOMER@EXAMPLE.COM ", "Password123"));

        assertEquals("jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals("customer@example.com", response.email());
        verify(jwtService).generateToken("customer@example.com");
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> userService.loginUser(new LoginRequest("missing@example.com", "Password123")));
        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void loginRejectsIncorrectPassword() {
        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user("customer@example.com", "encoded-password")));
        when(passwordEncoder.matches("WrongPass123", "encoded-password")).thenReturn(false);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> userService.loginUser(new LoginRequest("customer@example.com", "WrongPass123")));

        assertEquals("Invalid email or password", error.getMessage());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void loginDoesNotIssueTokenWhenPasswordDoesNotMatch() {
        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user("customer@example.com", "hash")));
        when(passwordEncoder.matches("bad-password", "hash")).thenReturn(false);
        assertThrows(IllegalArgumentException.class,
                () -> userService.loginUser(new LoginRequest("customer@example.com", "bad-password")));
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginNormalizesEmailBeforeRepositoryLookup() {
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> userService.loginUser(new LoginRequest(" CUSTOMER@EXAMPLE.COM ", "Password123")));
        verify(userRepository).findByEmail("customer@example.com");
    }

    private User user(String email, String password) {
        User user = new User();
        user.setFullName("Test Customer");
        user.setEmail(email);
        user.setPassword(password);
        user.setRole("CUSTOMER");
        return user;
    }
}
