package com.smartattendance.user;

import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.dto.CreateStaffUserRequest;
import com.smartattendance.user.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AdminUserIntegrationTest {
    private static final String ADMIN_EMAIL = "provision-admin@example.test";
    private static final String TEACHER_EMAIL = "provision-teacher@example.test";
    private static final String STUDENT_EMAIL = "provision-student@example.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ClassSessionRepository classSessionRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearData() {
        attendanceRepository.deleteAll();
        classSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
        createUser("Provision Admin", ADMIN_EMAIL, UserRole.ADMIN);
        createUser("Provision Teacher", TEACHER_EMAIL, UserRole.TEACHER);
        createUser("Provision Student", STUDENT_EMAIL, UserRole.STUDENT);
    }

    @Test
    void adminCreatesTeacherWithNormalizedEmailAndSafeResponse() throws Exception {
        CreateStaffUserRequest request = new CreateStaffUserRequest("New Teacher",
                "  New.Teacher@Example.Test ", "a-very-safe-password", "TEACHER");
        String response = mockMvc.perform(post("/api/admin/users")
                        .with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new.teacher@example.test"))
                .andExpect(jsonPath("$.role").value("TEACHER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        assertThat(response).doesNotContain("a-very-safe-password");
        User savedTeacher = userRepository.findByEmail("new.teacher@example.test").orElseThrow();
        assertThat(passwordEncoder.matches("a-very-safe-password", savedTeacher.getPasswordHash())).isTrue();
    }

    @Test
    void unauthenticatedTeacherAndStudentCannotUseAdminEndpoint() throws Exception {
        String request = objectMapper.writeValueAsString(new CreateStaffUserRequest(
                "New Admin", "new-admin@example.test", "a-very-safe-password", "ADMIN"));

        mockMvc.perform(post("/api/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/users")
                        .with(user(TEACHER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/users")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());

        assertThat(userRepository.existsByEmail("new-admin@example.test")).isFalse();
    }

    @Test
    void rejectsStaffRequestsWithInvalidPasswordOrStudentRole() throws Exception {
        String tooLongPassword = "a".repeat(73);
        for (CreateStaffUserRequest request : new CreateStaffUserRequest[]{
                new CreateStaffUserRequest("New Teacher", "short@example.test", "too-short", "TEACHER"),
                new CreateStaffUserRequest("New Teacher", "long@example.test", tooLongPassword, "TEACHER"),
                new CreateStaffUserRequest("New Student", "student-role@example.test",
                        "a-very-safe-password", "STUDENT")
        }) {
            mockMvc.perform(post("/api/admin/users")
                            .with(user(ADMIN_EMAIL).roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    private void createUser(String name, String email, UserRole role) {
        userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }
}
