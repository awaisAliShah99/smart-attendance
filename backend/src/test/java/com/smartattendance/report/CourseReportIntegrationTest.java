package com.smartattendance.report;

import com.smartattendance.attendance.domain.Attendance;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.enrollment.domain.Enrollment;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class CourseReportIntegrationTest {
    private static final String TEACHER_EMAIL = "report-teacher@example.test";
    private static final String OTHER_TEACHER_EMAIL = "other-report-teacher@example.test";
    private static final Instant SESSION_START = Instant.parse("2026-11-28T10:00:00Z");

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
    private User formulaStudent;
    private User fullyAttendingStudent;

    @BeforeEach
    void setUp() {
        attendanceRepository.deleteAll();
        classSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        User teacher = createUser("Report Teacher", TEACHER_EMAIL, UserRole.TEACHER);
        createUser("Other Report Teacher", OTHER_TEACHER_EMAIL, UserRole.TEACHER);
        course = courseRepository.save(new Course("RPT101", "Report Course", teacher));
        formulaStudent = createUser("=HYPERLINK(\"x,y\")\nNext", "formula@example.test", UserRole.STUDENT);
        fullyAttendingStudent = createUser("Full Attender", "full@example.test", UserRole.STUDENT);
        User zeroAttendanceStudent = createUser("Zero, \"Student\"\nSecond line",
                "zero@example.test", UserRole.STUDENT);
        enrollmentRepository.saveAll(List.of(
                new Enrollment(course, formulaStudent),
                new Enrollment(course, fullyAttendingStudent),
                new Enrollment(course, zeroAttendanceStudent)));

        List<ClassSession> sessions = List.of(
                saveSession("Session 1"), saveSession("Session 2"), saveSession("Session 3"));
        attendanceRepository.save(new Attendance(java.util.UUID.randomUUID(), sessions.get(0),
                formulaStudent, SESSION_START, 0));
        attendanceRepository.save(new Attendance(java.util.UUID.randomUUID(), sessions.get(1),
                formulaStudent, SESSION_START, 0));
        for (ClassSession session : sessions) {
            attendanceRepository.save(new Attendance(java.util.UUID.randomUUID(), session,
                    fullyAttendingStudent, SESSION_START, 0));
        }
    }

    @Test
    void reportIncludesEveryStudentAndSafelySerializesCsv() throws Exception {
        mockMvc.perform(get(reportPath())
                        .with(user("formula@example.test").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(reportPath())
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());

        String body = mockMvc.perform(get(reportPath())
                        .with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"course-attendance-report.csv\""))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains(
                "\"'=HYPERLINK(\"\"x,y\"\")\nNext\",\"formula@example.test\",\"2\",\"3\",\"66.7\"\r\n",
                "\"Full Attender\",\"full@example.test\",\"3\",\"3\",\"100.0\"\r\n",
                "\"Zero, \"\"Student\"\"\nSecond line\",\"zero@example.test\",\"0\",\"3\",\"0.0\"\r\n");
        assertThat(body).doesNotContain("101.0", "RPT101", "Report Course");
    }

    private ClassSession saveSession(String title) {
        return classSessionRepository.save(new ClassSession(course, title, SESSION_START, SESSION_START.plusSeconds(60),
                40.0, -70.0, 100));
    }

    private User createUser(String name, String email, UserRole role) {
        return userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }

    private String reportPath() {
        return "/api/courses/" + course.getId() + "/report";
    }
}
