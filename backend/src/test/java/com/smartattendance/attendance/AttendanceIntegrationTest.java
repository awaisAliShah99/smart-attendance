package com.smartattendance.attendance;

import com.smartattendance.attendance.dto.MarkAttendanceRequest;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.attendance.service.QrTokenService;
import com.smartattendance.attendance.service.QrTokenClaims;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.enrollment.domain.Enrollment;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(AttendanceIntegrationTest.TestClockConfiguration.class)
class AttendanceIntegrationTest {
    private static final String OWNER_EMAIL = "attendance-owner@example.test";
    private static final String OTHER_TEACHER_EMAIL = "attendance-other-teacher@example.test";
    private static final String STUDENT_EMAIL = "attendance-student@example.test";
    private static final String OTHER_STUDENT_EMAIL = "attendance-other-student@example.test";
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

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
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private QrTokenService qrTokenService;

    @Autowired
    private MutableClock clock;

    private User student;
    private User otherStudent;
    private Course course;
    private ClassSession session;

    @BeforeEach
    void setUp() {
        clock.setInstant(NOW);
        attendanceRepository.deleteAll();
        classSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        User owner = createUser("Attendance Owner", OWNER_EMAIL, UserRole.TEACHER);
        createUser("Other Teacher", OTHER_TEACHER_EMAIL, UserRole.TEACHER);
        student = createUser("Attendance Student", STUDENT_EMAIL, UserRole.STUDENT);
        otherStudent = createUser("Other Student", OTHER_STUDENT_EMAIL, UserRole.STUDENT);
        course = courseRepository.save(new Course("ATT101", "Attendance Course", owner));
        enrollmentRepository.save(new Enrollment(course, student));
        session = saveSession("Active session", NOW.minusSeconds(60), NOW.plusSeconds(300));
    }

    @Test
    void teacherCanIssueQrOnlyForOwnedActiveSession() throws Exception {
        String response = mockMvc.perform(get(qrPath(session.getId()))
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(response).get("token").asText();
        QrTokenClaims claims = qrTokenService.verify(token);
        assertThat(claims.sessionId()).isEqualTo(session.getId());
        assertThat(claims.expiresAt()).isEqualTo(NOW.plusSeconds(30));

        mockMvc.perform(get(qrPath(session.getId()))
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(qrPath(session.getId()))
                        .with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isForbidden());

        ClassSession endedSession = saveSession("Ended session",
                NOW.minusSeconds(120), NOW.minusSeconds(1));
        mockMvc.perform(get(qrPath(endedSession.getId()))
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isConflict());
    }

    @Test
    void enrolledStudentMarksAttendanceUsingServerIdentityAndClock() throws Exception {
        String token = qrTokenService.issue(session.getId()).token();
        String body = """
                {"token":"%s","latitude":40.0,"longitude":-70.0,"studentId":"%s"}
                """.formatted(token, otherStudent.getId());
        mockMvc.perform(post(attendancePath(session.getId()))
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(session.getId().toString()))
                .andExpect(jsonPath("$.markedAt").value(NOW.toString()))
                .andExpect(jsonPath("$.distanceMeters").value(0.0));

        assertThat(attendanceRepository.existsBySession_IdAndStudent_Id(session.getId(), student.getId())).isTrue();
        assertThat(attendanceRepository.existsBySession_IdAndStudent_Id(session.getId(), otherStudent.getId())).isFalse();
    }

    @Test
    void teacherReadsSessionAttendanceWithoutInterferingWithStudentSubmission() throws Exception {
        mockMvc.perform(get(attendancePath(session.getId()))
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get(attendancePath(session.getId()))
                        .with(user(STUDENT_EMAIL).roles("STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(attendancePath(session.getId()))
                        .with(user(OTHER_TEACHER_EMAIL).roles("TEACHER")))
                .andExpect(status().isNotFound());

        String token = qrTokenService.issue(session.getId()).token();
        mockMvc.perform(post(attendancePath(session.getId()))
                        .with(user(STUDENT_EMAIL).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MarkAttendanceRequest(token, 40.0, -70.0))))
                .andExpect(status().isOk());

        mockMvc.perform(get(attendancePath(session.getId()))
                        .with(user(OWNER_EMAIL).roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(student.getId().toString()))
                .andExpect(jsonPath("$[0].studentEmail").value(STUDENT_EMAIL));
    }

    @Test
    void allAttendanceRejectionsUseSameResponse() throws Exception {
        String validToken = qrTokenService.issue(session.getId()).token();
        String otherSessionToken = qrTokenService.issue(UUID.randomUUID()).token();
        ClassSession inactiveSession = saveSession("Inactive session",
                NOW.minusSeconds(120), NOW.minusSeconds(1));
        String inactiveToken = qrTokenService.issue(inactiveSession.getId()).token();

        List<MvcResult> results = List.of(
                submit(session.getId(), "not-a-token", STUDENT_EMAIL, 40.0, -70.0),
                submit(session.getId(), validToken, OTHER_STUDENT_EMAIL, 40.0, -70.0),
                submit(session.getId(), otherSessionToken, STUDENT_EMAIL, 40.0, -70.0),
                submit(inactiveSession.getId(), inactiveToken, STUDENT_EMAIL, 40.0, -70.0),
                submit(session.getId(), validToken, STUDENT_EMAIL, 40.0, -68.0)
        );
        assertThat(results).allSatisfy(result -> {
            assertThat(result.getResponse().getStatus()).isEqualTo(400);
            assertThat(result.getResponse().getContentAsString())
                    .isEqualTo("{\"error\":\"Attendance could not be recorded.\"}");
        });

        clock.setInstant(NOW);
        String expiredToken = qrTokenService.issue(session.getId()).token();
        clock.setInstant(NOW.plusSeconds(31));
        MvcResult expiredResult = submit(session.getId(), expiredToken, STUDENT_EMAIL, 40.0, -70.0);
        assertThat(expiredResult.getResponse().getStatus()).isEqualTo(400);
        assertThat(expiredResult.getResponse().getContentAsString())
                .isEqualTo("{\"error\":\"Attendance could not be recorded.\"}");
    }

    @Test
    void duplicateMarkingIsRejectedIncludingConcurrentRequests() throws Exception {
        String token = qrTokenService.issue(session.getId()).token();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> submitAfter(start, token));
            Future<Integer> second = executor.submit(() -> submitAfter(start, token));
            start.countDown();
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(200, 409);
            assertThat(attendanceRepository.count()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void onlyStudentsCanSubmitAndCoordinatesAreValidated() throws Exception {
        String token = qrTokenService.issue(session.getId()).token();
        mockMvc.perform(post(attendancePath(session.getId()))
                        .with(user(OWNER_EMAIL).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MarkAttendanceRequest(token, 40.0, -70.0))))
                .andExpect(status().isForbidden());
        for (MarkAttendanceRequest invalid : new MarkAttendanceRequest[]{
                new MarkAttendanceRequest(token, 90.01, -70.0),
                new MarkAttendanceRequest(token, 40.0, -180.01),
                new MarkAttendanceRequest(token, Double.NaN, -70.0),
                new MarkAttendanceRequest(token, 40.0, Double.POSITIVE_INFINITY)
        }) {
            mockMvc.perform(post(attendancePath(session.getId()))
                            .with(user(STUDENT_EMAIL).roles("STUDENT"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Attendance could not be recorded."));
        }
    }

    private MvcResult submit(UUID sessionId, String token, String email,
                             double latitude, double longitude) throws Exception {
        return mockMvc.perform(post(attendancePath(sessionId))
                        .with(user(email).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MarkAttendanceRequest(token, latitude, longitude))))
                .andReturn();
    }

    private int submitAfter(CountDownLatch start, String token) throws Exception {
        start.await();
        return submit(session.getId(), token, STUDENT_EMAIL, 40.0, -70.0).getResponse().getStatus();
    }

    private ClassSession saveSession(String title, Instant startsAt, Instant endsAt) {
        return classSessionRepository.save(new ClassSession(course, title, startsAt, endsAt,
                40.0, -70.0, 100));
    }

    private User createUser(String name, String email, UserRole role) {
        return userRepository.save(new User(name, email, passwordEncoder.encode("test-password"), role));
    }

    private String qrPath(UUID sessionId) {
        return "/api/sessions/" + sessionId + "/qr";
    }

    private String attendancePath(UUID sessionId) {
        return "/api/sessions/" + sessionId + "/attendance";
    }

    @TestConfiguration
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock attendanceTestClock() {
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
