package com.smartattendance.user;

import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import com.smartattendance.user.service.AdminBootstrapRunner;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.bootstrap.admin.enabled=true",
        "ADMIN_EMAIL=bootstrap-admin@example.test",
        "ADMIN_PASSWORD=bootstrap-test-password"
})
class AdminBootstrapTest {
    private static final String ADMIN_EMAIL = "bootstrap-admin@example.test";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AdminBootstrapRunner bootstrapRunner;

    @AfterEach
    void cleanUp() {
        userRepository.findByEmail(ADMIN_EMAIL).ifPresent(userRepository::delete);
    }

    @Test
    void createsAdminOnceAndDoesNotPromoteAnExistingNonAdmin() throws Exception {
        bootstrapRunner.run(new DefaultApplicationArguments(new String[0]));
        User bootstrappedAdmin = userRepository.findByEmail(ADMIN_EMAIL).orElseThrow();
        assertThat(bootstrappedAdmin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(passwordEncoder.matches("bootstrap-test-password", bootstrappedAdmin.getPasswordHash()))
                .isTrue();

        bootstrapRunner.run(new DefaultApplicationArguments(new String[0]));
        bootstrapRunner.run(new DefaultApplicationArguments(new String[0]));
        assertThat(userRepository.countByRole(UserRole.ADMIN)).isEqualTo(1);

        userRepository.delete(bootstrappedAdmin);
        User existingStudent = userRepository.save(new User("Existing Student", ADMIN_EMAIL,
                passwordEncoder.encode("existing-student-password"), UserRole.STUDENT));

        assertThatIllegalStateException()
                .isThrownBy(() -> bootstrapRunner.run(new DefaultApplicationArguments(new String[0])))
                .withMessageContaining("belongs to a non-admin account");
        assertThat(userRepository.findById(existingStudent.getId()).orElseThrow().getRole())
                .isEqualTo(UserRole.STUDENT);
    }

    @Test
    void rejectsMissingOrTooShortBootstrapCredentials() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new AdminBootstrapRunner(null, null, ADMIN_EMAIL, "")
                        .run(new DefaultApplicationArguments(new String[0])))
                .withMessageContaining("ADMIN_EMAIL and ADMIN_PASSWORD must both be set");
        assertThatIllegalStateException()
                .isThrownBy(() -> new AdminBootstrapRunner(null, null, ADMIN_EMAIL, "short")
                        .run(new DefaultApplicationArguments(new String[0])))
                .withMessageContaining("ADMIN_PASSWORD must be at least 12 characters");
    }
}
