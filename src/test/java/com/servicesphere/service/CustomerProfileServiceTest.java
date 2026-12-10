package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CustomerProfileRequest;
import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceTest {
    @Mock private UserRepository userRepository;
    @InjectMocks private CustomerProfileService service;

    @Test
    void updatesCustomerNameAndPhoneAfterTrimming() {
        User customer = new User();
        customer.setRole("CUSTOMER");
        customer.setFullName("Old Name");
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(userRepository.save(customer)).thenReturn(customer);
        CustomerProfileRequest request = new CustomerProfileRequest();
        request.setFullName("  New Name  ");
        request.setPhone("  +919876543210 ");

        var result = service.updateProfile("customer@example.com", request);

        assertEquals("New Name", result.fullName());
        assertEquals("+919876543210", result.phone());
    }

    @Test
    void rejectsProviderAccountFromCustomerProfile() {
        User provider = new User();
        provider.setRole("PROVIDER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(provider));

        assertThrows(ResponseStatusException.class, () -> service.getProfile("provider@example.com"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void clearsOptionalPhoneWhenBlank() {
        User customer = new User();
        customer.setRole("CUSTOMER");
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(userRepository.save(customer)).thenReturn(customer);
        CustomerProfileRequest request = new CustomerProfileRequest();
        request.setFullName("Customer");
        request.setPhone(" ");

        var result = service.updateProfile("customer@example.com", request);

        assertNull(result.phone());
    }
}
