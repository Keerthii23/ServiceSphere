package com.servicesphere.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.servicesphere.entity.ServiceReview;
import com.servicesphere.dto.ProviderRatingSummary;

public interface ServiceReviewRepository extends JpaRepository<ServiceReview, Long> {

    boolean existsByBookingId(Long bookingId);

    List<ServiceReview> findByProviderIdOrderByCreatedAtDesc(Long providerId);

    Page<ServiceReview> findByProviderId(Long providerId, Pageable pageable);

    @Query("""
            select new com.servicesphere.dto.ProviderRatingSummary(
                review.provider.id, avg(review.rating), count(review.id))
            from ServiceReview review
            group by review.provider.id
            """)
    List<ProviderRatingSummary> findProviderRatingSummaries();

    @Query("select review.booking.id from ServiceReview review where review.customer.id = :customerId")
    List<Long> findBookingIdsByCustomerId(@Param("customerId") Long customerId);
}
