package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CreateReviewRequest;
import com.servicesphere.dto.ReviewResponse;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.ServiceReview;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.ServiceReviewRepository;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ServiceReviewServiceTest {

    @Mock private ServiceReviewRepository reviewRepository;
    @Mock private ServiceBookingRepository bookingRepository;
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private ServiceReviewService reviewService;

    private User customer;
    private ServiceProvider provider;
    private ServiceBooking booking;

    @BeforeEach
    void setUp() {
        customer = mock(User.class);
        when(customer.getId()).thenReturn(11L);
        when(customer.getRole()).thenReturn("CUSTOMER");
        when(customer.getFullName()).thenReturn("Test Customer");

        User providerUser = mock(User.class);
        when(providerUser.getFullName()).thenReturn("Test Provider");
        provider = mock(ServiceProvider.class);
        when(provider.getId()).thenReturn(33L);
        when(provider.getUser()).thenReturn(providerUser);

        booking = mock(ServiceBooking.class);
        when(booking.getId()).thenReturn(7L);
        when(booking.getCustomer()).thenReturn(customer);
        when(booking.getProvider()).thenReturn(provider);
        when(booking.getStatus()).thenReturn(BookingStatus.COMPLETED);

        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
    }

    @Test
    void createsReviewForCustomersCompletedBooking() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(7L)).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(ServiceReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReviewResponse response = reviewService.createReview(
                "customer@example.com", 7L, new CreateReviewRequest(5, " Excellent service "));

        assertEquals(7L, response.bookingId());
        assertEquals(33L, response.providerId());
        assertEquals("Test Customer", response.customerName());
        assertEquals(5, response.rating());
        assertEquals("Excellent service", response.comment());
    }

    @Test
    void createsReviewWithoutOptionalComment() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(7L)).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(ServiceReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReviewResponse response = reviewService.createReview(
                "customer@example.com", 7L, new CreateReviewRequest(4, null));

        assertEquals(4, response.rating());
        assertNull(response.comment());
    }

    @Test
    void returnsNotFoundWhenReviewingUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "missing@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(bookingRepository, reviewRepository);
    }

    @Test
    void deniesProviderFromSubmittingCustomerReview() {
        User providerAccount = mock(User.class);
        when(providerAccount.getRole()).thenReturn("PROVIDER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(providerAccount));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "provider@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(bookingRepository, reviewRepository);
    }

    @Test
    void rejectsReviewForBookingOwnedByAnotherCustomer() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "customer@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void rejectsReviewBeforeBookingIsCompleted() {
        when(booking.getStatus()).thenReturn(BookingStatus.ACCEPTED);
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "customer@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void preventsMoreThanOneReviewForBooking() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(7L)).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "customer@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(409, error.getStatusCode().value());
        verify(reviewRepository, never()).saveAndFlush(any(ServiceReview.class));
    }

    @Test
    void returnsConflictWhenConcurrentReviewViolatesUniqueBookingConstraint() {
        when(bookingRepository.findByIdAndCustomerId(7L, 11L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(7L)).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(ServiceReview.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "Duplicate review for booking"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.createReview(
                        "customer@example.com", 7L, new CreateReviewRequest(5, "Good")));

        assertEquals(409, error.getStatusCode().value());
        assertEquals("A review has already been submitted for this booking.", error.getReason());
        verify(reviewRepository).saveAndFlush(any(ServiceReview.class));
    }

    @Test
    void returnsReviewedBookingIdsForCustomer() {
        when(reviewRepository.findBookingIdsByCustomerId(11L)).thenReturn(List.of(7L, 8L));

        assertEquals(List.of(7L, 8L), reviewService.getReviewedBookingIds("customer@example.com"));
    }

    @Test
    void returnsReviewsForExistingProvider() {
        ServiceReview review = mock(ServiceReview.class);
        when(review.getBooking()).thenReturn(booking);
        when(review.getProvider()).thenReturn(provider);
        when(review.getCustomer()).thenReturn(customer);
        when(review.getRating()).thenReturn(4);
        when(review.getComment()).thenReturn("Good");
        when(reviewRepository.findByProviderIdOrderByCreatedAtDesc(33L)).thenReturn(List.of(review));
        when(providerRepository.existsById(33L)).thenReturn(true);

        List<ReviewResponse> reviews = reviewService.getProviderReviews(33L);

        assertEquals(1, reviews.size());
        assertEquals(4, reviews.get(0).rating());
        assertEquals("Good", reviews.get(0).comment());
    }

    @Test
    void returnsProviderRatingSummaries() {
        List<com.servicesphere.dto.ProviderRatingSummary> expected = List.of(
                new com.servicesphere.dto.ProviderRatingSummary(33L, 4.5, 2L));
        when(reviewRepository.findProviderRatingSummaries()).thenReturn(expected);

        assertEquals(expected, reviewService.getProviderRatingSummaries());
    }

    @Test
    void returnsNotFoundForUnknownProviderReviews() {
        when(providerRepository.existsById(404L)).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.getProviderReviews(404L));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void rejectsReviewHistoryLookupWhenUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.getReviewedBookingIds("missing@example.com"));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void deniesProviderFromViewingCustomerReviewHistory() {
        User providerAccount = mock(User.class);
        when(providerAccount.getRole()).thenReturn("PROVIDER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(providerAccount));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reviewService.getReviewedBookingIds("provider@example.com"));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(reviewRepository);
    }
}
