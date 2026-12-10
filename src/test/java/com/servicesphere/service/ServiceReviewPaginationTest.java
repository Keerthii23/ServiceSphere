package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.servicesphere.entity.ServiceReview;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceReviewRepository;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ServiceReviewPaginationTest {
    @Mock private ServiceReviewRepository reviewRepository;
    @Mock private ServiceBookingRepository bookingRepository;
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private ServiceReviewService reviewService;

    @Test
    void returnsRequestedReviewPageWithStableNewestFirstSort() {
        ServiceReview review = new ServiceReview();
        ServiceBooking booking = new ServiceBooking();
        ServiceProvider provider = new ServiceProvider();
        User customer = new User();
        customer.setFullName("Test Customer");
        booking.setProvider(provider);
        review.setBooking(booking);
        review.setProvider(provider);
        review.setCustomer(customer);
        review.setRating(5);
        PageRequest pageable = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ServiceReview> expected = new PageImpl<>(List.of(review), pageable, 12);
        when(providerRepository.existsById(9L)).thenReturn(true);
        when(reviewRepository.findByProviderId(9L, pageable)).thenReturn(expected);

        Page<?> result = reviewService.getProviderReviews(9L, pageable);

        assertEquals(12, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertEquals(1, result.getNumberOfElements());
        verify(reviewRepository).findByProviderId(9L, pageable);
    }

    @Test
    void rejectsPaginationForUnknownProvider() {
        when(providerRepository.existsById(404L)).thenReturn(false);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> reviewService.getProviderReviews(404L, PageRequest.of(0, 10)));
        verifyNoInteractions(reviewRepository);
    }
}
