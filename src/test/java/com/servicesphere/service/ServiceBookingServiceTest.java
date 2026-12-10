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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.dto.RescheduleBookingRequest;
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
@MockitoSettings(strictness = Strictness.LENIENT)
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
    void providerCannotCompleteBookingThatIsStillPending() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus(
                        "provider@example.com", 7L, BookingStatus.COMPLETED));

        assertEquals(409, error.getStatusCode().value());
        verify(bookingRepository, never()).save(any(ServiceBooking.class));
    }

    @Test
    void providerCannotRejectBookingAfterAcceptingIt() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.ACCEPTED);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus(
                        "provider@example.com", 7L, BookingStatus.REJECTED));

        assertEquals(409, error.getStatusCode().value());
        verify(bookingRepository, never()).save(any(ServiceBooking.class));
    }

    @Test
    void customerCanCancelOwnPendingBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.cancelCustomerBooking("customer@example.com", 7L);

        assertEquals(BookingStatus.CANCELLED, response.status());
    }

    @Test
    void rejectsBookingWhenScheduledTimeIsMissing() {
        request.setScheduledAt(null);

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(providerRepository, categoryRepository, bookingRepository);
    }

    @Test
    void rejectsBookingWhenCustomerDoesNotExist() {
        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("missing@example.com", request));
        verifyNoInteractions(providerRepository, categoryRepository, bookingRepository);
    }

    @Test
    void rejectsBookingWhenProviderDoesNotExist() {
        when(providerRepository.findById(33L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(categoryRepository, bookingRepository);
    }

    @Test
    void rejectsBookingWhenCategoryDoesNotExist() {
        when(categoryRepository.findById(44L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingWhenCategoryIsInactive() {
        category.setActive(false);

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void customerCanListOwnBookings() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findByCustomerIdOrderByScheduledAtDesc(11L)).thenReturn(java.util.List.of(booking));

        var response = bookingService.getCustomerBookings("customer@example.com");

        assertEquals(1, response.size());
        assertEquals(BookingStatus.PENDING, response.get(0).status());
    }

    @Test
    void providerCanListAssignedBookings() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findByProviderUserIdOrderByScheduledAtDesc(22L)).thenReturn(java.util.List.of(booking));

        var response = bookingService.getProviderBookings("provider@example.com");

        assertEquals(1, response.size());
        assertEquals(BookingStatus.PENDING, response.get(0).status());
    }

    @Test
    void customerCannotUseProviderBookingList() {
        assertThrows(ResponseStatusException.class,
                () -> bookingService.getProviderBookings("customer@example.com"));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void providerCannotUseCustomerBookingList() {
        assertThrows(ResponseStatusException.class,
                () -> bookingService.getCustomerBookings("provider@example.com"));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsProviderStatusOutsideAllowedValues() {
        assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.PENDING));
        verify(bookingRepository, never()).findById(any());
    }

    @Test
    void rejectsProviderStatusWhenBookingDoesNotExist() {
        when(bookingRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.ACCEPTED));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void providerCanRejectOwnPendingBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.REJECTED);

        assertEquals(BookingStatus.REJECTED, response.status());
    }

    @Test
    void providerCanCompleteOwnAcceptedBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.ACCEPTED);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.updateProviderStatus("provider@example.com", 7L, BookingStatus.COMPLETED);

        assertEquals(BookingStatus.COMPLETED, response.status());
    }

    @Test
    void customerCanCancelOwnAcceptedBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.ACCEPTED);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        var response = bookingService.cancelCustomerBooking("customer@example.com", 7L);

        assertEquals(BookingStatus.CANCELLED, response.status());
    }

    @Test
    void rejectsCancellationWhenBookingDoesNotBelongToCustomer() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> bookingService.cancelCustomerBooking("customer@example.com", 7L));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsCancellationAfterBookingIsCompleted() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.COMPLETED);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));

        assertThrows(ResponseStatusException.class,
                () -> bookingService.cancelCustomerBooking("customer@example.com", 7L));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void providerCannotCancelCustomerBooking() {
        assertThrows(ResponseStatusException.class,
                () -> bookingService.cancelCustomerBooking("provider@example.com", 7L));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingWhenProviderAvailabilityIsNull() {
        when(provider.getAvailable()).thenReturn(null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));

        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingWhenProviderVerificationStatusIsNull() {
        when(provider.getVerificationStatus()).thenReturn(null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.createBooking("customer@example.com", request));

        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void customerCanRescheduleOwnPendingBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.PENDING);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);
        RescheduleBookingRequest update = new RescheduleBookingRequest();
        LocalDateTime nextTime = LocalDateTime.now().plusDays(5);
        update.setScheduledAt(nextTime);

        var response = bookingService.rescheduleCustomerBooking("customer@example.com", 7L, update);

        assertEquals(nextTime, response.scheduledAt());
        verify(bookingRepository).save(booking);
    }

    @Test
    void rejectsRescheduleWhenBookingDoesNotBelongToCustomer() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.empty());
        RescheduleBookingRequest update = new RescheduleBookingRequest();
        update.setScheduledAt(LocalDateTime.now().plusDays(3));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.rescheduleCustomerBooking("customer@example.com", 7L, update));

        assertEquals(404, error.getStatusCode().value());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsRescheduleAfterProviderAcceptsBooking() {
        ServiceBooking booking = bookingFor(providerUser, customer, BookingStatus.ACCEPTED);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        RescheduleBookingRequest update = new RescheduleBookingRequest();
        update.setScheduledAt(LocalDateTime.now().plusDays(3));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.rescheduleCustomerBooking("customer@example.com", 7L, update));

        assertEquals(409, error.getStatusCode().value());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsRescheduleWhenNewTimeIsInThePast() {
        RescheduleBookingRequest update = new RescheduleBookingRequest();
        update.setScheduledAt(LocalDateTime.now().minusMinutes(1));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> bookingService.rescheduleCustomerBooking("customer@example.com", 7L, update));

        assertEquals(400, error.getStatusCode().value());
        verify(bookingRepository, never()).findByIdAndCustomerId(any(), any());
    }

    private ServiceBooking bookingFor(User assignedProvider, User bookingCustomer, BookingStatus status) {
        when(provider.getUser()).thenReturn(assignedProvider);
        ServiceBooking booking = new ServiceBooking();
        booking.setProvider(provider);
        booking.setCustomer(bookingCustomer);
        booking.setCategory(category);
        booking.setScheduledAt(request.getScheduledAt());
        booking.setServiceAddress("12 Main Road");
        booking.setDescription("Cleaning");
        booking.setQuotedHourlyRate(new BigDecimal("400.00"));
        booking.setStatus(status);
        return booking;
    }
}
