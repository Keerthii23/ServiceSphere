package com.servicesphere.repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.Collection;

import com.servicesphere.entity.BookingStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import com.servicesphere.entity.ServiceBooking;

public interface ServiceBookingRepository extends JpaRepository<ServiceBooking, Long> {
    List<ServiceBooking> findByCustomerIdOrderByScheduledAtDesc(Long customerId);
    List<ServiceBooking> findByProviderUserIdOrderByScheduledAtDesc(Long providerUserId);
    Optional<ServiceBooking> findByIdAndCustomerId(Long id, Long customerId);
    long countByStatus(BookingStatus status);
    boolean existsByProviderIdAndScheduledAtAndStatusIn(
            Long providerId, LocalDateTime scheduledAt, Collection<BookingStatus> statuses);
}
