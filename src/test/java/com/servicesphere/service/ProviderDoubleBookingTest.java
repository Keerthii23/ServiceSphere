package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProviderDoubleBookingTest {
    @Mock private ServiceBookingRepository bookingRepository;
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private ServiceCategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private ServiceBookingService bookingService;

    @Test
    void rejectsSecondActiveBookingForSameProviderAndTime() {
        User customer = mock(User.class);
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(customer.getId()).thenReturn(11L);
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));

        ServiceProvider provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(21L);
        when(provider.getAvailable()).thenReturn(true);
        when(provider.getVerificationStatus()).thenReturn("VERIFIED");
        when(providerRepository.findById(21L)).thenReturn(Optional.of(provider));

        ServiceCategory category = mock(ServiceCategory.class);
        when(category.getId()).thenReturn(31L);
        when(category.isActive()).thenReturn(true);
        when(provider.getCategories()).thenReturn(Set.of(category));
        when(categoryRepository.findById(31L)).thenReturn(Optional.of(category));

        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(2);
        when(bookingRepository.existsByProviderIdAndScheduledAtAndStatusIn(
                21L, scheduledAt, java.util.List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED)))
                .thenReturn(true);

        CreateBookingRequest request = new CreateBookingRequest();
        request.setProviderId(21L);
        request.setCategoryId(31L);
        request.setScheduledAt(scheduledAt);
        request.setServiceAddress("Guntur");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(bookingRepository, never()).save(any());
    }
}
