package com.smartattendance.session;

import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import com.smartattendance.enrollment.domain.Enrollment;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.dto.CreateSessionRequest;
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

import java.time.Instant;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ClassSessionAccessIntegrationTest {
    private static final String OWNER_EMAIL = "session-owner@example.test";
    private static final String OTHER_TEACHER_EMAIL = "session-other@example.test";
    private static final String ENROLLED_STUDENT_EMAIL = "session-enrolled@example.test";
    private static final String OTHER_STUDENT_EMAIL = "session-other-student@example.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ClassSessionRepository classSessionRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Course course;

    @BeforeEach
    void clearData() {
        attendanceRepository.deleteAll();
        classSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        User owner = createUser("Session Owner", OWNER_EMAIL, UserRole.TEACHER);
        createUser("Other Teacher", OTHER_TEACHER_EMAIL, UserRole.TEACHER);
        User enrolledStudent = createUser("Enrolled Student", ENROLLED_STUDENT_EMAIL, UserRole.STUDENT);
        createUser("Other Student", OTHER_STUDENT_EMAIL, UserRole.STUDENT);
        course = courseRepository.save(new Course("SESS101", "Session Course", owner));
        enrollmentRepository.save(new Enrollment(course, enrolledStudent));
        classSessionRepository.save(new ClassSession(course, "Existing session",
                Instant.parse("2026-11-28T10:00:00Z"), Instant.parse("2026-11-28T11:00:00Z"),
                40.0, -70.0, 100));
    }

    @Test
    void ownerAndEnrolledStudentCanListSessionsButOtherUsersReceiveNotFound() throws Exception {
        String url = "/api/courses/" + course.getId() + "/sessions";
        mockMvc.perform(get(url).with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Existing session"));
        mockMvc.perform(get(url).with(user(ENROLLED_STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get(url).with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(url).with(user(OTHER_STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/courses/00000000-0000-0000-0000-000000000001/sessions")
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyOwningTeacherCanCreateSessionsAndRadiusMustBeWithinBounds() throws Exception {
        String url = "/api/courses/" + course.getId() + "/sessions";
        CreateSessionRequest validRequest = new CreateSessionRequest("New session",
                Instant.parse("2026-11-29T10:00:00Z"), Instant.parse("2026-11-29T11:00:00Z"),
                40.0, -70.0, 1000);
        mockMvc.perform(post(url)
                        .with(user(OWNER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.radiusMeters").value(1000));

        mockMvc.perform(post(url)
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url)
                        .with(user(ENROLLED_STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isForbidden());

        CreateSessionRequest tooSmall = new CreateSessionRequest("Too small",
                Instant.parse("2026-11-30T10:00:00Z"), Instant.parse("2026-11-30T11:00:00Z"),
                40.0, -70.0, 0);
        CreateSessionRequest tooLarge = new CreateSessionRequest("Too large",
                Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T11:00:00Z"),
                40.0, -70.0, 1001);
        for (CreateSessionRequest invalid : new CreateSessionRequest[]{tooSmall, tooLarge}) {
            mockMvc.perform(post(url)
                            .with(user(OWNER_EMAIL).roles("TEACHER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }
    }

    private User createUser(String name, String email, UserRole role) {
        return userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }
}
