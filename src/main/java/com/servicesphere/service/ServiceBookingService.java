package com.servicesphere.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.BookingResponse;
import com.servicesphere.dto.CreateBookingRequest;
import com.servicesphere.dto.RescheduleBookingRequest;
import com.servicesphere.entity.BookingStatus;
import com.servicesphere.entity.ServiceBooking;
import com.servicesphere.entity.ServiceCategory;
import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.entity.User;
import com.servicesphere.repository.ServiceBookingRepository;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;
import com.servicesphere.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class ServiceBookingService {
    private final ServiceBookingRepository bookingRepository;
    private final ServiceProviderRepository providerRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ServiceBookingService(ServiceBookingRepository bookingRepository,
            ServiceProviderRepository providerRepository,
            ServiceCategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BookingResponse createBooking(String customerEmail, CreateBookingRequest request) {
        User customer = findUser(customerEmail);
        requireRole(customer, "CUSTOMER");
        if (request.getScheduledAt() == null || !request.getScheduledAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking time must be in the future.");
        }

        ServiceProvider provider = providerRepository.findById(request.getProviderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service provider not found."));
        if (!Boolean.TRUE.equals(provider.getAvailable())
                || !"VERIFIED".equals(provider.getVerificationStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This provider is not currently bookable.");
        }

        ServiceCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service category not found."));
        if (!category.isActive() || provider.getCategories().stream().noneMatch(c -> c.getId().equals(category.getId()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected category is not offered by this provider.");
        }

        boolean slotTaken = bookingRepository.existsByProviderIdAndScheduledAtAndStatusIn(
                provider.getId(), request.getScheduledAt(),
                List.of(BookingStatus.PENDING, BookingStatus.ACCEPTED));
        if (slotTaken) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This provider already has a booking at the selected time.");
        }

        ServiceBooking booking = new ServiceBooking();
        booking.setCustomer(customer);
        booking.setProvider(provider);
        booking.setCategory(category);
        booking.setScheduledAt(request.getScheduledAt());
        booking.setServiceAddress(request.getServiceAddress().trim());
        booking.setDescription(request.getDescription());
        booking.setQuotedHourlyRate(provider.getHourlyRate());
        booking.setStatus(BookingStatus.PENDING);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public List<BookingResponse> getCustomerBookings(String email) {
        User customer = findUser(email);
        requireRole(customer, "CUSTOMER");
        return bookingRepository.findByCustomerIdOrderByScheduledAtDesc(customer.getId())
                .stream().map(BookingResponse::from).toList();
    }

    public List<BookingResponse> getProviderBookings(String email) {
        User providerUser = findUser(email);
        requireRole(providerUser, "PROVIDER");
        return bookingRepository.findByProviderUserIdOrderByScheduledAtDesc(providerUser.getId())
                .stream().map(BookingResponse::from).toList();
    }

    @Transactional
    public BookingResponse updateProviderStatus(String email, Long bookingId, BookingStatus nextStatus) {
        User providerUser = findUser(email);
        requireRole(providerUser, "PROVIDER");
        if (nextStatus != BookingStatus.ACCEPTED && nextStatus != BookingStatus.REJECTED
                && nextStatus != BookingStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provider cannot set this booking status.");
        }
        ServiceBooking booking = findBooking(bookingId);
        if (!booking.getProvider().getUser().getId().equals(providerUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update another provider's booking.");
        }
        boolean allowed = (booking.getStatus() == BookingStatus.PENDING
                    && (nextStatus == BookingStatus.ACCEPTED || nextStatus == BookingStatus.REJECTED))
                || (booking.getStatus() == BookingStatus.ACCEPTED && nextStatus == BookingStatus.COMPLETED);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid booking status transition.");
        }
        booking.setStatus(nextStatus);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse cancelCustomerBooking(String email, Long bookingId) {
        User customer = findUser(email);
        requireRole(customer, "CUSTOMER");
        ServiceBooking booking = bookingRepository.findByIdAndCustomerId(bookingId, customer.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking can no longer be cancelled.");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse rescheduleCustomerBooking(String email, Long bookingId, RescheduleBookingRequest request) {
        User customer = findUser(email);
        requireRole(customer, "CUSTOMER");
        if (request.getScheduledAt() == null || !request.getScheduledAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New booking time must be in the future.");
        }
        ServiceBooking booking = bookingRepository.findByIdAndCustomerId(bookingId, customer.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only pending bookings can be rescheduled. Contact the provider for accepted bookings.");
        }
        booking.setScheduledAt(request.getScheduledAt());
        return BookingResponse.from(bookingRepository.save(booking));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private ServiceBooking findBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
    }

    private void requireRole(User user, String role) {
        if (!role.equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your account.");
        }
    }
}
