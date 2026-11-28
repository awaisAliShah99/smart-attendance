package com.smartattendance.user.repository;

import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(UserRole role);

    long countByRole(UserRole role);

    Optional<User> findByEmailAndRole(String email, UserRole role);
}
