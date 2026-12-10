package com.servicesphere.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.servicesphere.entity.ServiceReview;

public interface ServiceReviewRepository extends JpaRepository<ServiceReview, Long> {

    boolean existsByBookingId(Long bookingId);

    List<ServiceReview> findByProviderIdOrderByCreatedAtDesc(Long providerId);

    @Query("select review.booking.id from ServiceReview review where review.customer.id = :customerId")
    List<Long> findBookingIdsByCustomerId(@Param("customerId") Long customerId);
}
