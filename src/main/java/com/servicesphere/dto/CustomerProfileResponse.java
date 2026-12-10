package com.servicesphere.dto;

import com.servicesphere.entity.User;

public record CustomerProfileResponse(Long id, String fullName, String email, String phone) {
    public static CustomerProfileResponse from(User user) {
        return new CustomerProfileResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone());
    }
}
