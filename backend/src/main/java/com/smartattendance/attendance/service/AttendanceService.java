package com.smartattendance.attendance.service;

import com.smartattendance.attendance.dto.AttendanceResponse;
import com.smartattendance.attendance.dto.MarkAttendanceRequest;
import com.smartattendance.attendance.dto.QrTokenResponse;
import com.smartattendance.attendance.dto.SessionAttendanceResponse;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AttendanceService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AttendanceService.class);

    private final AttendanceRepository attendanceRepository;
    private final ClassSessionRepository classSessionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final QrTokenService qrTokenService;
    private final Clock clock;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             ClassSessionRepository classSessionRepository,
                             EnrollmentRepository enrollmentRepository,
                             UserRepository userRepository,
                             QrTokenService qrTokenService,
                             Clock clock) {
        this.attendanceRepository = attendanceRepository;
        this.classSessionRepository = classSessionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.qrTokenService = qrTokenService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public QrTokenResponse issueQrToken(UUID sessionId, String teacherEmail) {
        ClassSession session = classSessionRepository.findById(sessionId)
                .orElseThrow(ResourceNotFoundException::new);
        if (!session.getCourse().getTeacher().getEmail().equals(teacherEmail)) {
            throw new ResourceNotFoundException();
        }
        if (!isActive(session, Instant.now(clock))) {
            throw new SessionNotActiveException();
        }
        return qrTokenService.issue(sessionId);
    }

    @Transactional(readOnly = true)
    public List<SessionAttendanceResponse> listAttendance(UUID sessionId, String teacherEmail) {
        ClassSession session = classSessionRepository.findById(sessionId)
                .orElseThrow(ResourceNotFoundException::new);
        if (!session.getCourse().getTeacher().getEmail().equals(teacherEmail)) {
            throw new ResourceNotFoundException();
        }
        return attendanceRepository.findAllBySession_IdOrderByMarkedAtAsc(sessionId)
                .stream().map(SessionAttendanceResponse::from).toList();
    }

    @Transactional
    public AttendanceResponse markAttendance(UUID sessionId, MarkAttendanceRequest request, String studentEmail) {
        ClassSession session = classSessionRepository.findById(sessionId).orElse(null);
        if (session == null) {
            return reject("session_not_found");
        }

        QrTokenClaims claims;
        try {
            claims = qrTokenService.verify(request.token());
        } catch (QrTokenVerificationException exception) {
            return reject("qr_token_" + exception.getReason().name().toLowerCase());
        }
        if (!claims.sessionId().equals(sessionId)) {
            return reject("session_claim_mismatch");
        }

        Instant now = Instant.now(clock);
        if (!isActive(session, now)) {
            return reject("session_inactive");
        }
        if (!Double.isFinite(request.latitude()) || !Double.isFinite(request.longitude())
                || request.latitude() < -90 || request.latitude() > 90
                || request.longitude() < -180 || request.longitude() > 180) {
            return reject("invalid_coordinates");
        }

        User student = userRepository.findByEmail(studentEmail).orElse(null);
        if (student == null || !enrollmentRepository.existsByCourse_IdAndStudent_Id(
                session.getCourse().getId(), student.getId())) {
            return reject("student_not_enrolled");
        }
        if (attendanceRepository.existsBySession_IdAndStudent_Id(sessionId, student.getId())) {
            return rejectDuplicate();
        }

        double distanceMeters = GeoDistance.haversineMeters(session.getLatitude(), session.getLongitude(),
                request.latitude(), request.longitude());
        if (distanceMeters > session.getRadiusMeters()) {
            return reject("student_outside_radius");
        }
        UUID attendanceId = UUID.randomUUID();
        int inserted = attendanceRepository.insertIfAbsent(attendanceId, sessionId, student.getId(),
                now, distanceMeters);
        if (inserted == 0) {
            return rejectDuplicate();
        }
        return new AttendanceResponse(attendanceId, sessionId, now, distanceMeters);
    }

    private boolean isActive(ClassSession session, Instant now) {
        return !now.isBefore(session.getStartsAt()) && now.isBefore(session.getEndsAt());
    }

    private AttendanceResponse reject(String reason) {
        LOGGER.warn("Attendance rejected: {}", reason);
        throw new AttendanceRejectedException();
    }

    private AttendanceResponse rejectDuplicate() {
        LOGGER.warn("Attendance rejected: already_marked");
        throw new AttendanceAlreadyMarkedException();
    }
}
