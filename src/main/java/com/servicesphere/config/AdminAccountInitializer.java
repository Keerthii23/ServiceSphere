package com.servicesphere.config;

import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.servicesphere.entity.User;
import com.servicesphere.repository.UserRepository;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public AdminAccountInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${servicesphere.admin.email:}") String adminEmail,
            @Value("${servicesphere.admin.password:}") String adminPassword,
            @Value("${servicesphere.admin.full-name:ServiceSphere Admin}") String adminFullName) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean emailConfigured = adminEmail != null && !adminEmail.isBlank();
        boolean passwordConfigured = adminPassword != null && !adminPassword.isBlank();

        if (!emailConfigured && !passwordConfigured) {
            return;
        }
        if (!emailConfigured || !passwordConfigured) {
            throw new IllegalStateException(
                    "Both servicesphere.admin.email and servicesphere.admin.password must be configured.");
        }
        if (adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "The initial administrator password must contain at least 12 characters.");
        }

        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        Optional<User> existingUser = userRepository.findByEmail(normalizedEmail);
        if (existingUser.isPresent()) {
            if (!"ADMIN".equals(existingUser.get().getRole())) {
                throw new IllegalStateException(
                        "The configured administrator email already belongs to a non-admin account.");
            }
            return;
        }

        User admin = new User();
        admin.setFullName(adminFullName == null || adminFullName.isBlank()
                ? "ServiceSphere Admin" : adminFullName.trim());
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");
        userRepository.save(admin);
    }
}
