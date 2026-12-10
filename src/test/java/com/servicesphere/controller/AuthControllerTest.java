package com.servicesphere.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.servicesphere.dto.LoginRequest;
import com.servicesphere.dto.LoginResponse;
import com.servicesphere.dto.RegisterRequest;
import com.servicesphere.entity.User;
import com.servicesphere.service.UserService;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private UserService userService;
    @InjectMocks private AuthController controller;
    private User customer;
    private User provider;

    @BeforeEach
    void setUp() {
        customer = user("CUSTOMER");
        provider = user("PROVIDER");
    }

    @Test
    void registerReturnsCreatedResponseWithoutPassword() {
        when(userService.registerUser(any(RegisterRequest.class))).thenReturn(customer);
        ResponseEntity<?> response = controller.register(new RegisterRequest());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().toString().contains("password"));
        verify(userService).registerUser(any(RegisterRequest.class));
    }

    @Test
    void registerReturnsConflictWhenEmailAlreadyExists() {
        when(userService.registerUser(any(RegisterRequest.class)))
                .thenThrow(new IllegalArgumentException("Email is already registered"));
        ResponseEntity<?> response = controller.register(new RegisterRequest());
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Email is already registered", response.getBody());
    }

    @Test
    void providerRegistrationCreatesProviderRoleAccount() {
        when(userService.registerProviderUser(any(RegisterRequest.class))).thenReturn(provider);
        ResponseEntity<?> response = controller.registerProvider(new RegisterRequest());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("PROVIDER"));
        verify(userService).registerProviderUser(any(RegisterRequest.class));
        verify(userService, never()).registerUser(any(RegisterRequest.class));
    }

    @Test
    void providerRegistrationReturnsConflictForDuplicateEmail() {
        when(userService.registerProviderUser(any(RegisterRequest.class)))
                .thenThrow(new IllegalArgumentException("Email is already registered"));
        ResponseEntity<?> response = controller.registerProvider(new RegisterRequest());
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Email is already registered", response.getBody());
    }

    @Test
    void loginReturnsTokenResponseForValidCredentials() {
        LoginResponse login = new LoginResponse("jwt-token", "Bearer", 7L,
                "Test Customer", "customer@example.com", "CUSTOMER");
        when(userService.loginUser(any(LoginRequest.class))).thenReturn(login);
        ResponseEntity<?> response = controller.login(
                new LoginRequest("customer@example.com", "Password123"));
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(login, response.getBody());
    }

    @Test
    void loginReturnsUnauthorizedForInvalidCredentials() {
        when(userService.loginUser(any(LoginRequest.class)))
                .thenThrow(new IllegalArgumentException("Invalid email or password"));
        ResponseEntity<?> response = controller.login(
                new LoginRequest("customer@example.com", "WrongPass123"));
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password", response.getBody());
    }

    @Test
    void currentUserResponseContainsAuthenticatedEmail() {
        var authentication = new UsernamePasswordAuthenticationToken("customer@example.com", null);
        ResponseEntity<?> response = controller.getCurrentUser(authentication);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(Map.of("email", "customer@example.com", "authenticated", true), response.getBody());
    }

    private User user(String role) {
        User user = new User();
        user.setFullName("Test Customer");
        user.setEmail("customer@example.com");
        user.setPhone("9876543210");
        user.setRole(role);
        return user;
    }
}
