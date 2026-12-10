package com.servicesphere.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.ServiceReview;
import com.servicesphere.entity.User;

@DataJpaTest
class ServiceReviewRepositoryTest {

    @Autowired private EntityManager entityManager;
    @Autowired private ServiceReviewRepository reviewRepository;

    private User customer;
    private ServiceProvider provider;
    private ServiceCategory category;
    private ServiceBooking firstBooking;
    private ServiceBooking secondBooking;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setFullName("Review Customer");
        customer.setEmail("review-customer@example.com");
        customer.setPassword("hashed-password");
        customer.setRole("CUSTOMER");
        entityManager.persist(customer);

        User providerUser = new User();
        providerUser.setFullName("Review Provider");
        providerUser.setEmail("review-provider@example.com");
        providerUser.setPassword("hashed-password");
        providerUser.setRole("PROVIDER");
        entityManager.persist(providerUser);

        category = new ServiceCategory("Review Cleaning", "Cleaning services", null);
        entityManager.persist(category);

        provider = new ServiceProvider();
        provider.setUser(providerUser);
        provider.setBio("Experienced cleaner");
        provider.setExperienceYears(5);
        provider.setServiceArea("Guntur");
        provider.setHourlyRate(new BigDecimal("400.00"));
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        entityManager.persist(provider);

        firstBooking = booking(LocalDateTime.now().plusDays(1));
        secondBooking = booking(LocalDateTime.now().plusDays(2));
        entityManager.persist(firstBooking);
        entityManager.persist(secondBooking);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findsReviewedBookingIdsForTheCorrectCustomer() {
        ServiceBooking persistedBooking = entityManager.find(ServiceBooking.class, firstBooking.getId());
        User persistedCustomer = entityManager.find(User.class, customer.getId());
        ServiceProvider persistedProvider = entityManager.find(ServiceProvider.class, provider.getId());
        persistReview(persistedBooking, persistedCustomer, persistedProvider, 5);
        entityManager.flush();
        entityManager.clear();

        assertEquals(java.util.List.of(firstBooking.getId()),
                reviewRepository.findBookingIdsByCustomerId(customer.getId()));
    }

    @Test
    void calculatesAverageRatingAndReviewCountPerProvider() {
        User persistedCustomer = entityManager.find(User.class, customer.getId());
        ServiceProvider persistedProvider = entityManager.find(ServiceProvider.class, provider.getId());
        persistReview(entityManager.find(ServiceBooking.class, firstBooking.getId()),
                persistedCustomer, persistedProvider, 5);
        persistReview(entityManager.find(ServiceBooking.class, secondBooking.getId()),
                persistedCustomer, persistedProvider, 3);
        entityManager.flush();
        entityManager.clear();

        var summaries = reviewRepository.findProviderRatingSummaries();

        assertEquals(1, summaries.size());
        assertEquals(provider.getId(), summaries.getFirst().providerId());
        assertEquals(4.0, summaries.getFirst().averageRating(), 0.001);
        assertEquals(2L, summaries.getFirst().reviewCount());
    }

    @Test
    void returnsProviderReviewsInDescendingCreationTimeOrder() {
        User persistedCustomer = entityManager.find(User.class, customer.getId());
        ServiceProvider persistedProvider = entityManager.find(ServiceProvider.class, provider.getId());
        ServiceBooking olderBooking = entityManager.find(ServiceBooking.class, firstBooking.getId());
        ServiceBooking newerBooking = entityManager.find(ServiceBooking.class, secondBooking.getId());
        persistReview(olderBooking, persistedCustomer, persistedProvider, 2);
        persistReview(newerBooking, persistedCustomer, persistedProvider, 5);
        entityManager.flush();

        entityManager.createNativeQuery(
                "update service_reviews set created_at = :createdAt where booking_id = :bookingId")
                .setParameter("createdAt", LocalDateTime.of(2025, 1, 1, 10, 0))
                .setParameter("bookingId", firstBooking.getId())
                .executeUpdate();
        entityManager.createNativeQuery(
                "update service_reviews set created_at = :createdAt where booking_id = :bookingId")
                .setParameter("createdAt", LocalDateTime.of(2025, 1, 2, 10, 0))
                .setParameter("bookingId", secondBooking.getId())
                .executeUpdate();
        entityManager.clear();

        var reviews = reviewRepository.findByProviderIdOrderByCreatedAtDesc(provider.getId());

        assertEquals(2, reviews.size());
        assertEquals(5, reviews.getFirst().getRating());
        assertEquals(2, reviews.getLast().getRating());
    }

    @Test
    void databaseRejectsMoreThanOneReviewForTheSameBooking() {
        User persistedCustomer = entityManager.find(User.class, customer.getId());
        ServiceProvider persistedProvider = entityManager.find(ServiceProvider.class, provider.getId());
        ServiceBooking persistedBooking = entityManager.find(ServiceBooking.class, firstBooking.getId());
        persistReview(persistedBooking, persistedCustomer, persistedProvider, 5);
        entityManager.flush();

        ServiceReview duplicate = new ServiceReview();
        duplicate.setBooking(persistedBooking);
        duplicate.setCustomer(persistedCustomer);
        duplicate.setProvider(persistedProvider);
        duplicate.setRating(4);
        assertThrows(PersistenceException.class, () -> {
            entityManager.persist(duplicate);
            entityManager.flush();
        });
    }

    private ServiceBooking booking(LocalDateTime scheduledAt) {
        ServiceBooking booking = new ServiceBooking();
        booking.setCustomer(customer);
        booking.setProvider(provider);
        booking.setCategory(category);
        booking.setScheduledAt(scheduledAt);
        booking.setServiceAddress("12 Review Road");
        booking.setQuotedHourlyRate(new BigDecimal("400.00"));
        booking.setStatus(BookingStatus.COMPLETED);
        return booking;
    }

    private void persistReview(ServiceBooking booking, User reviewCustomer,
            ServiceProvider reviewProvider, int rating) {
        ServiceReview review = new ServiceReview();
        review.setBooking(booking);
        review.setCustomer(reviewCustomer);
        review.setProvider(reviewProvider);
        review.setRating(rating);
        review.setComment("Repository integration review");
        entityManager.persist(review);
    }
}
