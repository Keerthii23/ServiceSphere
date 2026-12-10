package com.servicesphere.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.servicesphere.dto.CustomerProfileRequest;
import com.servicesphere.dto.CustomerProfileResponse;
import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class CustomerProfileService {
    private final UserRepository userRepository;

    public CustomerProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public CustomerProfileResponse getProfile(String email) {
        return CustomerProfileResponse.from(findCustomer(email));
    }

    @Transactional
    public CustomerProfileResponse updateProfile(String email, CustomerProfileRequest request) {
        User customer = findCustomer(email);
        String fullName = request.getFullName() == null ? "" : request.getFullName().trim();
        if (fullName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Full name is required.");
        }
        customer.setFullName(fullName);
        String phone = request.getPhone();
        customer.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        return CustomerProfileResponse.from(userRepository.save(customer));
    }

    private User findCustomer(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (!"CUSTOMER".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers can access this profile.");
        }
        return user;
    }
}
