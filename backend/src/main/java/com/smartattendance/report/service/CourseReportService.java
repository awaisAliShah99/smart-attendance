package com.smartattendance.report.service;

import com.smartattendance.attendance.domain.Attendance;
import com.smartattendance.attendance.repository.AttendanceRepository;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.service.CourseService;
import com.smartattendance.enrollment.domain.Enrollment;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CourseReportService {
    private static final String CSV_HEADER =
            "\"Student Name\",\"Email\",\"Sessions Attended\",\"Total Sessions\",\"Attendance Percentage\"\r\n";

    private final CourseService courseService;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassSessionRepository classSessionRepository;
    private final AttendanceRepository attendanceRepository;

    public CourseReportService(CourseService courseService, EnrollmentRepository enrollmentRepository,
                               ClassSessionRepository classSessionRepository,
                               AttendanceRepository attendanceRepository) {
        this.courseService = courseService;
        this.enrollmentRepository = enrollmentRepository;
        this.classSessionRepository = classSessionRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Transactional(readOnly = true)
    public String createReport(UUID courseId, String teacherEmail) {
        Course course = courseService.requireOwnedCourse(courseId, teacherEmail);
        List<Enrollment> enrollments = enrollmentRepository.findAllByCourse_IdOrderByStudent_NameAsc(course.getId());
        List<UUID> sessionIds = classSessionRepository.findAllByCourse_IdOrderByStartsAtAsc(course.getId())
                .stream().map(ClassSession::getId).toList();
        Map<UUID, Integer> attendanceCounts = new HashMap<>();
        if (!sessionIds.isEmpty()) {
            for (Attendance attendance : attendanceRepository.findAllBySession_IdIn(sessionIds)) {
                attendanceCounts.merge(attendance.getStudent().getId(), 1, Integer::sum);
            }
        }

        StringBuilder csv = new StringBuilder(CSV_HEADER);
        int totalSessions = sessionIds.size();
        for (Enrollment enrollment : enrollments) {
            User student = enrollment.getStudent();
            int attended = Math.min(attendanceCounts.getOrDefault(student.getId(), 0), totalSessions);
            double percentage = totalSessions == 0 ? 0.0
                    : Math.round(attended * 1000.0 / totalSessions) / 10.0;
            csv.append(csvRow(student.getName(), student.getEmail(), Integer.toString(attended),
                    Integer.toString(totalSessions), String.format(Locale.ROOT, "%.1f", percentage)));
        }
        return csv.toString();
    }

    private String csvRow(String... cells) {
        return Arrays.stream(cells)
                .map(this::csvCell)
                .collect(Collectors.joining(",")) + "\r\n";
    }

    private String csvCell(String value) {
        String safeValue = value;
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            safeValue = "'" + value;
        }
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }
}
