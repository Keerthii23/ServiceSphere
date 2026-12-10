package com.servicesphere.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;

@DataJpaTest
class ServiceBookingRepositoryTest {

    @Autowired private EntityManager entityManager;
    @Autowired private ServiceBookingRepository bookingRepository;

    private User firstCustomer;
    private User secondCustomer;
    private User firstProviderUser;
    private User secondProviderUser;
    private ServiceProvider firstProvider;
    private ServiceProvider secondProvider;
    private ServiceCategory category;
    private ServiceBooking firstBooking;

    @BeforeEach
    void setUp() {
        firstCustomer = user("first-customer@example.com", "CUSTOMER");
        secondCustomer = user("second-customer@example.com", "CUSTOMER");
        firstProviderUser = user("first-provider@example.com", "PROVIDER");
        secondProviderUser = user("second-provider@example.com", "PROVIDER");

        firstProvider = provider(firstProviderUser, "First Provider");
        secondProvider = provider(secondProviderUser, "Second Provider");
        category = new ServiceCategory("Booking Repository Cleaning", "Cleaning", null);

        entityManager.persist(firstCustomer);
        entityManager.persist(secondCustomer);
        entityManager.persist(firstProviderUser);
        entityManager.persist(secondProviderUser);
        entityManager.persist(category);
        entityManager.persist(firstProvider);
        entityManager.persist(secondProvider);

        firstBooking = booking(firstCustomer, firstProvider, LocalDateTime.of(2030, 1, 3, 10, 0));
        ServiceBooking secondCustomerBooking = booking(
                secondCustomer, firstProvider, LocalDateTime.of(2030, 1, 2, 10, 0));
        ServiceBooking secondProviderBooking = booking(
                firstCustomer, secondProvider, LocalDateTime.of(2030, 1, 1, 10, 0));

        entityManager.persist(firstBooking);
        entityManager.persist(secondCustomerBooking);
        entityManager.persist(secondProviderBooking);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void returnsOnlyCustomerBookingsInDescendingScheduleOrder() {
        var bookings = bookingRepository.findByCustomerIdOrderByScheduledAtDesc(firstCustomer.getId());

        assertEquals(2, bookings.size());
        assertEquals(LocalDateTime.of(2030, 1, 3, 10, 0), bookings.getFirst().getScheduledAt());
        assertEquals(LocalDateTime.of(2030, 1, 1, 10, 0), bookings.getLast().getScheduledAt());
        assertTrue(bookings.stream().allMatch(booking ->
                booking.getCustomer().getId().equals(firstCustomer.getId())));
    }

    @Test
    void returnsOnlyBookingsAssignedToProviderUserInDescendingOrder() {
        var bookings = bookingRepository.findByProviderUserIdOrderByScheduledAtDesc(firstProviderUser.getId());

        assertEquals(2, bookings.size());
        assertEquals(LocalDateTime.of(2030, 1, 3, 10, 0), bookings.getFirst().getScheduledAt());
        assertEquals(LocalDateTime.of(2030, 1, 2, 10, 0), bookings.getLast().getScheduledAt());
        assertTrue(bookings.stream().allMatch(booking ->
                booking.getProvider().getUser().getId().equals(firstProviderUser.getId())));
    }

    @Test
    void customerScopedLookupDoesNotReturnAnotherCustomersBooking() {
        assertTrue(bookingRepository.findByIdAndCustomerId(
                firstBooking.getId(), firstCustomer.getId()).isPresent());
        assertTrue(bookingRepository.findByIdAndCustomerId(
                firstBooking.getId(), secondCustomer.getId()).isEmpty());
    }

    private User user(String email, String role) {
        User user = new User();
        user.setFullName(role + " Test");
        user.setEmail(email);
        user.setPassword("hashed-password");
        user.setRole(role);
        return user;
    }

    private ServiceProvider provider(User user, String bio) {
        ServiceProvider provider = new ServiceProvider();
        provider.setUser(user);
        provider.setBio(bio);
        provider.setExperienceYears(3);
        provider.setServiceArea("Guntur");
        provider.setHourlyRate(new BigDecimal("350.00"));
        provider.setVerificationStatus("VERIFIED");
        provider.setAvailable(true);
        return provider;
    }

    private ServiceBooking booking(User customer, ServiceProvider provider, LocalDateTime scheduledAt) {
        ServiceBooking booking = new ServiceBooking();
        booking.setCustomer(customer);
        booking.setProvider(provider);
        booking.setCategory(category);
        booking.setScheduledAt(scheduledAt);
        booking.setServiceAddress("12 Booking Road");
        booking.setQuotedHourlyRate(new BigDecimal("350.00"));
        booking.setStatus(BookingStatus.PENDING);
        return booking;
    }
}
