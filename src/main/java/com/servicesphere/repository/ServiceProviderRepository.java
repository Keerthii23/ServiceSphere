
package com.servicesphere.repository;

import java.util.List;
import java.util.Optional;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.servicesphere.entity.ServiceProvider;

public interface ServiceProviderRepository
        extends JpaRepository<ServiceProvider, Long> {

    Optional<ServiceProvider> findByUserId(Long userId);

    List<ServiceProvider> findByVerificationStatus(String verificationStatus);

    List<ServiceProvider> findByAvailableTrueAndVerificationStatus(
            String verificationStatus);

    boolean existsByUserId(Long userId);
    long countByVerificationStatus(String verificationStatus);
    long countByAvailableTrueAndVerificationStatus(String verificationStatus);

    @Query(value = """
            select distinct provider from ServiceProvider provider
            left join provider.categories category
            where provider.verificationStatus = 'VERIFIED'
              and (:area is null or lower(provider.serviceArea) like lower(concat('%', :area, '%')))
              and (:categoryId is null or category.id = :categoryId)
              and (:minRate is null or provider.hourlyRate >= :minRate)
              and (:maxRate is null or provider.hourlyRate <= :maxRate)
              and (:available is null or provider.available = :available)
            """,
            countQuery = """
            select count(distinct provider.id) from ServiceProvider provider
            left join provider.categories category
            where provider.verificationStatus = 'VERIFIED'
              and (:area is null or lower(provider.serviceArea) like lower(concat('%', :area, '%')))
              and (:categoryId is null or category.id = :categoryId)
              and (:minRate is null or provider.hourlyRate >= :minRate)
              and (:maxRate is null or provider.hourlyRate <= :maxRate)
              and (:available is null or provider.available = :available)
            """)
    Page<ServiceProvider> searchVerifiedProviders(
            @Param("area") String area,
            @Param("categoryId") Long categoryId,
            @Param("minRate") BigDecimal minRate,
            @Param("maxRate") BigDecimal maxRate,
            @Param("available") Boolean available,
            Pageable pageable);
}
