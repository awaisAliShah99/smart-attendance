package com.smartattendance.user.service;

import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@ConditionalOnProperty(prefix = "app.bootstrap.admin", name = "enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrapRunner(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                @Value("${ADMIN_EMAIL:}") String adminEmail,
                                @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Admin bootstrap is enabled, but ADMIN_EMAIL and ADMIN_PASSWORD must both be set.");
        }
        if (adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "Admin bootstrap is enabled, but ADMIN_PASSWORD must be at least 12 characters.");
        }

        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        User configuredEmailUser = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (configuredEmailUser != null) {
            if (configuredEmailUser.getRole() != UserRole.ADMIN) {
                throw new IllegalStateException(
                        "Admin bootstrap cannot use ADMIN_EMAIL because it belongs to a non-admin account.");
            }
            return;
        }
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            return;
        }

        userRepository.save(new User("Administrator", normalizedEmail,
                passwordEncoder.encode(adminPassword), UserRole.ADMIN));
    }
}
