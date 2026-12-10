package com.servicesphere.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.servicesphere.dto.AdminDashboardSummary;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {
    private final UserRepository userRepository;
    private final ServiceProviderRepository providerRepository;
    private final ServiceBookingRepository bookingRepository;

    public AdminDashboardService(
            UserRepository userRepository,
            ServiceProviderRepository providerRepository,
            ServiceBookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.providerRepository = providerRepository;
        this.bookingRepository = bookingRepository;
    }

    public AdminDashboardSummary getSummary() {
        long activeBookings = bookingRepository.countByStatus(BookingStatus.PENDING)
                + bookingRepository.countByStatus(BookingStatus.ACCEPTED);
        return new AdminDashboardSummary(
                providerRepository.countByVerificationStatus("PENDING"),
                activeBookings,
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                userRepository.countByRole("CUSTOMER"),
                userRepository.countByRole("PROVIDER"),
                providerRepository.countByAvailableTrueAndVerificationStatus("VERIFIED"));
    }
}
