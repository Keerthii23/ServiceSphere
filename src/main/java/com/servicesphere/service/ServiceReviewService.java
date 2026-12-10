package com.servicesphere.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CreateReviewRequest;
import com.servicesphere.dto.ReviewResponse;
import com.servicesphere.dto.ProviderRatingSummary;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceReview;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.ServiceReviewRepository;
import com.servicesphere.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class ServiceReviewService {

    private final ServiceReviewRepository reviewRepository;
    private final ServiceBookingRepository bookingRepository;
    private final ServiceProviderRepository providerRepository;
    private final UserRepository userRepository;

    public ServiceReviewService(
            ServiceReviewRepository reviewRepository,
            ServiceBookingRepository bookingRepository,
            ServiceProviderRepository providerRepository,
            UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.providerRepository = providerRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReviewResponse createReview(String customerEmail, Long bookingId, CreateReviewRequest request) {
        User customer = findCustomer(customerEmail);
        ServiceBooking booking = bookingRepository.findByIdAndCustomerId(bookingId, customer.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found."));

        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only completed bookings can be reviewed.");
        }
        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A review has already been submitted for this booking.");
        }

        ServiceReview review = new ServiceReview();
        review.setBooking(booking);
        review.setCustomer(customer);
        review.setProvider(booking.getProvider());
        review.setRating(request.getRating());
        review.setComment(request.getComment() == null ? null : request.getComment().trim());

        try {
            return ReviewResponse.from(reviewRepository.saveAndFlush(review));
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A review has already been submitted for this booking.",
                    exception);
        }
    }

    public List<Long> getReviewedBookingIds(String customerEmail) {
        User customer = findCustomer(customerEmail);
        return reviewRepository.findBookingIdsByCustomerId(customer.getId());
    }

    public List<ReviewResponse> getProviderReviews(Long providerId) {
        if (!providerRepository.existsById(providerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Service provider not found.");
        }
        return reviewRepository.findByProviderIdOrderByCreatedAtDesc(providerId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }

    public org.springframework.data.domain.Page<ReviewResponse> getProviderReviews(
            Long providerId, org.springframework.data.domain.Pageable pageable) {
        if (!providerRepository.existsById(providerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service provider not found.");
        }
        return reviewRepository.findByProviderId(providerId, pageable)
                .map(ReviewResponse::from);
    }

    public List<ProviderRatingSummary> getProviderRatingSummaries() {
        return reviewRepository.findProviderRatingSummaries();
    }

    private User findCustomer(String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));
        if (!"CUSTOMER".equals(customer.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only customers can submit or view their review history.");
        }
        return customer;
    }
}
