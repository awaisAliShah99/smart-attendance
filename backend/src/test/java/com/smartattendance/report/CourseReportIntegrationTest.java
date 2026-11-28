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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(CourseReportIntegrationTest.TestClockConfiguration.class)
class CourseReportIntegrationTest {
    private static final String TEACHER_EMAIL = "report-teacher@example.test";
    private static final String OTHER_TEACHER_EMAIL = "other-report-teacher@example.test";
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");
    private static final Instant SESSION_START = Instant.parse("2026-11-28T10:00:00Z");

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

    @Autowired
    private MutableClock clock;

    private Course course;
    private User formulaStudent;
    private User fullyAttendingStudent;

    @BeforeEach
    void setUp() {
        clock.setInstant(NOW);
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
        ClassSession futureSession = saveSession(course, "Future session", SESSION_START, NOW.plusSeconds(60));
        attendanceRepository.save(new Attendance(UUID.randomUUID(), futureSession,
                formulaStudent, SESSION_START, 0));
    }

    @Test
    void reportIncludesEveryStudentAndSafelySerializesCsv() throws Exception {
        mockMvc.perform(get(reportPath())
                        .with(user("formula@example.test").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(reportPath()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(reportPath())
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());

        String body = mockMvc.perform(get(reportPath())
                        .accept(MediaType.parseMediaType("text/csv"))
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

        String json = mockMvc.perform(get(reportPath())
                        .with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$[0].attended").value(2))
                .andExpect(jsonPath("$[0].totalEndedSessions").value(3))
                .andExpect(jsonPath("$[0].percentage").value(66.7))
                .andExpect(jsonPath("$[2].attended").value(0))
                .andReturn().getResponse().getContentAsString();
        assertThat(json).contains("formula@example.test");
        assertThat(objectMapper.readTree(json).get(0).get("attended").asLong())
                .isEqualTo(csvNumber(body, "formula@example.test", 0));
        assertThat(objectMapper.readTree(json).get(0).get("totalEndedSessions").asLong())
                .isEqualTo(csvNumber(body, "formula@example.test", 1));
        assertThat(objectMapper.readTree(json).get(0).get("percentage").asDouble())
                .isEqualTo(Double.parseDouble(csvValue(body, "formula@example.test", 2)));
    }

    @Test
    void courseWithNoEndedSessionsReportsZeroes() throws Exception {
        Course emptyCourse = courseRepository.save(new Course("EMPTY101", "Empty Course",
                course.getTeacher()));
        enrollmentRepository.save(new Enrollment(emptyCourse, formulaStudent));

        mockMvc.perform(get("/api/courses/" + emptyCourse.getId() + "/report")
                        .accept(MediaType.APPLICATION_JSON)
                        .with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attended").value(0))
                .andExpect(jsonPath("$[0].totalEndedSessions").value(0))
                .andExpect(jsonPath("$[0].percentage").value(0.0));
    }

    @Test
    void studentGetsOnlyTheirEnrolledCoursesAndMarkedSessions() throws Exception {
        Course secondCourse = courseRepository.save(new Course("RPT202", "Second Course",
                course.getTeacher()));
        enrollmentRepository.save(new Enrollment(secondCourse, formulaStudent));
        ClassSession secondCourseSession = saveSession(secondCourse, "Second course session",
                SESSION_START, SESSION_START.plusSeconds(60));
        attendanceRepository.save(new Attendance(UUID.randomUUID(), secondCourseSession,
                formulaStudent, SESSION_START, 0));

        mockMvc.perform(get("/api/me/attendance")
                        .with(user(TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/me/attendance"))
                .andExpect(status().isUnauthorized());

        String json = mockMvc.perform(get("/api/me/attendance")
                        .with(user("formula@example.test").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[0].attended").value(2))
                .andExpect(jsonPath("$.courses[0].totalEndedSessions").value(3))
                .andExpect(jsonPath("$.courses[0].percentage").value(66.7))
                .andExpect(jsonPath("$.courses[0].markedSessions.length()").value(3))
                .andReturn().getResponse().getContentAsString();
        Course otherOnlyCourse = courseRepository.save(new Course("OTHER203", "Other Course",
                course.getTeacher()));
        enrollmentRepository.save(new Enrollment(otherOnlyCourse, fullyAttendingStudent));
        ClassSession otherOnlySession = saveSession(otherOnlyCourse, "Other student's course session",
                SESSION_START, SESSION_START.plusSeconds(60));
        attendanceRepository.save(new Attendance(UUID.randomUUID(), otherOnlySession,
                fullyAttendingStudent, SESSION_START, 0));
        assertThat(json).contains("\"courseCode\":\"RPT101\"", "\"courseCode\":\"RPT202\"")
                .doesNotContain("\"courseCode\":\"OTHER203\"");

        mockMvc.perform(get("/api/me/attendance")
                        .with(user("full@example.test").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[0].markedSessions.length()").value(1))
                .andExpect(jsonPath("$.courses[1].markedSessions.length()").value(3));
    }

    private ClassSession saveSession(String title) {
        return saveSession(course, title, SESSION_START, SESSION_START.plusSeconds(60));
    }

    private ClassSession saveSession(Course ownerCourse, String title, Instant startsAt, Instant endsAt) {
        return classSessionRepository.save(new ClassSession(ownerCourse, title, startsAt, endsAt,
                40.0, -70.0, 100));
    }

    private long csvNumber(String csv, String email, int column) {
        return Long.parseLong(csvValue(csv, email, column));
    }

    private String csvValue(String csv, String email, int column) {
        return csv.lines().filter(line -> line.contains(email)).findFirst()
                .map(line -> line.substring(line.indexOf(email) + email.length() + 2)
                        .split(",")[column].replace("\"", ""))
                .orElseThrow();
    }

    private User createUser(String name, String email, UserRole role) {
        return userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }

    private String reportPath() {
        return "/api/courses/" + course.getId() + "/report";
    }

    @TestConfiguration
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock reportTestClock() {
            return new MutableClock(NOW);
        }
    }

    static class MutableClock extends Clock {
        private final AtomicReference<Instant> instant;

        MutableClock(Instant initialInstant) {
            instant = new AtomicReference<>(initialInstant);
        }

        void setInstant(Instant value) {
            instant.set(value);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant.get(), zone);
        }

        @Override
        public Instant instant() {
            return instant.get();
        }
    }
}
