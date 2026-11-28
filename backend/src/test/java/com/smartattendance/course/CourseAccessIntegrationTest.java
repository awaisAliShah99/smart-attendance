package com.smartattendance.course;

import com.smartattendance.course.dto.CreateCourseRequest;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class CourseAccessIntegrationTest {
    private static final String TEACHER_EMAIL = "course-teacher@example.test";
    private static final String STUDENT_EMAIL = "course-student@example.test";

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
        createUser("Course Teacher", TEACHER_EMAIL, UserRole.TEACHER);
        createUser("Course Student", STUDENT_EMAIL, UserRole.STUDENT);
    }

    @Test
    void teacherCreatesAndListsOwnedCourseAndStudentListsEnrolledCourses() throws Exception {
        mockMvc.perform(get("/api/courses").with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/courses").with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        String response = mockMvc.perform(post("/api/courses")
                        .with(user(TEACHER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCourseRequest("CS101", "Computer Science"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CS101"))
                .andReturn().getResponse().getContentAsString();
        String courseId = objectMapper.readTree(response).get("id").asText();

        mockMvc.perform(get("/api/courses").with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(courseId));
        mockMvc.perform(get("/api/courses").with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(post("/api/courses/" + courseId + "/enrollments")
                        .with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/courses").with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(courseId));
    }

    @Test
    void onlyTeachersCanCreateCoursesAndAdminsCannotListThem() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCourseRequest("CS101", "Computer Science"))))
                .andExpect(status().isForbidden());

        createUser("Course Admin", "course-admin@example.test", UserRole.ADMIN);
        mockMvc.perform(get("/api/courses").with(user("course-admin@example.test").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    private void createUser(String name, String email, UserRole role) {
        userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }
}
