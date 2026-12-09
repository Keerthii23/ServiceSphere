package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ServiceBookingServiceTest {
    @Mock private ServiceBookingRepository bookingRepository;
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private ServiceCategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private ServiceBookingService bookingService;

    private User customer;
    private User providerUser;
    private ServiceProvider provider;
    private ServiceCategory category;
    private CreateBookingRequest request;

    @BeforeEach
    void setUp() {
        customer = mock(User.class);
        when(customer.getId()).thenReturn(11L);
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(customer.getFullName()).thenReturn("Test Customer");
        providerUser = mock(User.class);
        when(providerUser.getId()).thenReturn(22L);
        when(providerUser.getRole()).thenReturn("PROVIDER");
        when(providerUser.getFullName()).thenReturn("Test Provider");
        provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(33L);
        when(provider.getUser()).thenReturn(providerUser);
        when(provider.getAvailable()).thenReturn(true);
        when(provider.getVerificationStatus()).thenReturn("VERIFIED");
        when(provider.getHourlyRate()).thenReturn(new BigDecimal("400.00"));
        category = new ServiceCategory("Cleaning", "Home cleaning", null);
        category.setId(44L);
        when(provider.getCategories()).thenReturn(Set.of(category));
        request = new CreateBookingRequest();
        request.setProviderId(33L);
        request.setCategoryId(44L);
        request.setScheduledAt(LocalDateTime.now().plusDays(2));
        request.setServiceAddress("  12 Main Road  ");
        request.setDescription("Deep cleaning");
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(providerUser));
        when(providerRepository.findById(33L)).thenReturn(Optional.of(provider));
        when(categoryRepository.findById(44L)).thenReturn(Optional.of(category));
    }

    @Test
    void createsPendingBookingAndSnapshotsProviderRate() {
        when(bookingRepository.save(any(ServiceBooking.class))).thenAnswer(call -> call.getArgument(0));

        var response = bookingService.createBooking("customer@example.com", request);

        assertEquals(BookingStatus.PENDING, response.status());
        assertEquals("12 Main Road", response.serviceAddress());
        assertEquals(new BigDecimal("400.00"), response.quotedHourlyRate());
        verify(bookingRepository).save(any(ServiceBooking.class));
    }

    @Test
    void rejectsBookingWhenAccountIsNotCustomer() {
        when(providerUser.getRole()).thenReturn("PROVIDER");

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("provider@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingForUnavailableProvider() {
        when(provider.getAvailable()).thenReturn(false);

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingForUnverifiedProvider() {
        when(provider.getVerificationStatus()).thenReturn("PENDING");

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsCategoryNotOfferedByProvider() {
        ServiceCategory other = new ServiceCategory("Electrical", "Electrical work", null);
        other.setId(55L);
        request.setCategoryId(55L);
        when(categoryRepository.findById(55L)).thenReturn(Optional.of(other));

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingScheduledInThePast() {
        request.setScheduledAt(LocalDateTime.now().minusMinutes(1));

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void providerCanAcceptOwnPendingBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.ACCEPTED);

        assertEquals(BookingStatus.ACCEPTED, response.status());
    }

    @Test
    void providerCannotUpdateAnotherProvidersBooking() {
        User anotherProvider = mock(User.class);
        when(anotherProvider.getId()).thenReturn(99L);
        ServiceBooking booking = bookingFor(anotherProvider, customer, BookingStatus.PENDING);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));

        assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.ACCEPTED));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsInvalidStatusTransition() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.REJECTED);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));

        assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.ACCEPTED));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void customerCanCancelOwnPendingBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.cancelCustomerBooking("customer@example.com", 7L);

        assertEquals(BookingStatus.CANCELLED, response.status());
    }

    private ServiceBooking bookingFor(User assignedProvider, User bookingCustomer, BookingStatus status) {
        ServiceBooking booking = mock(ServiceBooking.class);
        when(booking.getProvider()).thenReturn(provider);
        when(provider.getUser()).thenReturn(assignedProvider);
        when(booking.getCustomer()).thenReturn(bookingCustomer);
        when(bookingCustomer.getId()).thenReturn(11L);
        when(bookingCustomer.getFullName()).thenReturn("Test Customer");
        when(assignedProvider.getFullName()).thenReturn("Assigned Provider");
        when(booking.getCategory()).thenReturn(category);
        when(booking.getScheduledAt()).thenReturn(request.getScheduledAt());
        when(booking.getServiceAddress()).thenReturn("12 Main Road");
        when(booking.getDescription()).thenReturn("Cleaning");
        when(booking.getQuotedHourlyRate()).thenReturn(new BigDecimal("400.00"));
        when(booking.getStatus()).thenReturn(status);
        when(bookingRepository.save(booking)).thenAnswer(call -> {
            when(booking.getStatus()).thenReturn(status == BookingStatus.PENDING
                    ? BookingStatus.ACCEPTED : BookingStatus.CANCELLED);
            return booking;
        });
        return booking;
    }
}
