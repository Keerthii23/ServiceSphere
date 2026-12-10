package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.servicesphere.entity.BookingStatus;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private ServiceBookingRepository bookingRepository;
    @InjectMocks private AdminDashboardService service;

    @Test
    void aggregatesMarketplaceCountsIntoDashboardSummary() {
        when(bookingRepository.countByStatus(BookingStatus.PENDING)).thenReturn(3L);
        when(bookingRepository.countByStatus(BookingStatus.ACCEPTED)).thenReturn(2L);
        when(bookingRepository.countByStatus(BookingStatus.COMPLETED)).thenReturn(8L);
        when(providerRepository.countByVerificationStatus("PENDING")).thenReturn(4L);
        when(userRepository.countByRole("CUSTOMER")).thenReturn(20L);
        when(userRepository.countByRole("PROVIDER")).thenReturn(12L);
        when(providerRepository.countByAvailableTrueAndVerificationStatus("VERIFIED")).thenReturn(7L);

        var result = service.getSummary();

        assertEquals(4L, result.pendingProviders());
        assertEquals(5L, result.activeBookings());
        assertEquals(8L, result.completedBookings());
        assertEquals(20L, result.totalCustomers());
        assertEquals(12L, result.totalProviders());
        assertEquals(7L, result.availableProviders());
    }
}
