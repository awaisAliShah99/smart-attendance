package com.smartattendance.enrollment;

import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class EnrollmentIntegrationTest {
    private static final String OWNER_EMAIL = "enrollment-owner@example.test";
    private static final String OTHER_TEACHER_EMAIL = "enrollment-other@example.test";
    private static final String STUDENT_EMAIL = "enrollment-student@example.test";

    @Autowired
    private MockMvc mockMvc;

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

    private Course course;

    @BeforeEach
    void clearData() {
        attendanceRepository.deleteAll();
        classSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
        User owner = createUser("Enrollment Owner", OWNER_EMAIL, UserRole.TEACHER);
        createUser("Other Teacher", OTHER_TEACHER_EMAIL, UserRole.TEACHER);
        createUser("Enrollment Student", STUDENT_EMAIL, UserRole.STUDENT);
        course = courseRepository.save(new Course("ENR101", "Enrollment Course", owner));
    }

    @Test
    void simultaneousDuplicateEnrollmentsProduceOneSuccessAndOneConflict() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> enrollAfter(start));
            Future<Integer> second = executor.submit(() -> enrollAfter(start));
            start.countDown();

            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(201, 409);
            assertThat(enrollmentRepository.findAllByCourse_Id(course.getId())).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void studentCanEnrollByTrimmedCaseInsensitiveCourseCode() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"  enr101  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.courseId").value(course.getId().toString()))
                .andExpect(jsonPath("$.studentId").isNotEmpty());

        assertThat(enrollmentRepository.findAllByCourse_Id(course.getId())).hasSize(1);
    }

    @Test
    void enrollmentByUnknownCourseCodeReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"UNKNOWN\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource not found."));
    }

    @Test
    void enrollingByCodeTwiceReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"ENR101\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\" enr101 \"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void courseCodeEnrollmentRequiresStudentRole() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"ENR101\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void courseCodeEnrollmentRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"ENR101\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void courseCodeEnrollmentValidatesRequestBody() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\" \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"123456789012345678901234567890123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyOwningTeacherCanListEnrolledStudents() throws Exception {
        mockMvc.perform(post("/api/courses/" + course.getId() + "/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/courses/" + course.getId() + "/students")
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(STUDENT_EMAIL));
        mockMvc.perform(get("/api/courses/" + course.getId() + "/students")
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/courses/" + course.getId() + "/students")
                        .with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    private int enrollAfter(CountDownLatch start) throws Exception {
        start.await();
        MvcResult result = mockMvc.perform(post("/api/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"ENR101\"}"))
                .andReturn();
        return result.getResponse().getStatus();
    }

    private User createUser(String name, String email, UserRole role) {
        return userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }
}
