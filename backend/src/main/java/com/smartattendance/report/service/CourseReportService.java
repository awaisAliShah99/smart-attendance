package com.smartattendance.report.service;

import com.smartattendance.course.domain.Course;
import com.smartattendance.course.service.CourseService;
import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.report.dto.CourseStudentReport;
import com.smartattendance.report.dto.StudentAttendanceReport;
import com.smartattendance.report.repository.ReportRepository;
import com.smartattendance.report.repository.ReportRepository.CourseStudentAttendanceRow;
import com.smartattendance.report.repository.ReportRepository.StudentCourseAttendanceRow;
import com.smartattendance.report.repository.ReportRepository.StudentMarkedSessionRow;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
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
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final Clock clock;

    public CourseReportService(CourseService courseService, UserRepository userRepository,
                               ReportRepository reportRepository, Clock clock) {
        this.courseService = courseService;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public String createReport(UUID courseId, String teacherEmail) {
        Course course = courseService.requireOwnedCourse(courseId, teacherEmail);
        List<CourseStudentReport> rows = courseRows(course.getId());
        StringBuilder csv = new StringBuilder(CSV_HEADER);
        for (CourseStudentReport row : rows) {
            csv.append(csvRow(row.studentName(), row.studentEmail(), Long.toString(row.attended()),
                    Long.toString(row.totalEndedSessions()),
                    String.format(Locale.ROOT, "%.1f", row.percentage())));
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public List<CourseStudentReport> createJsonReport(UUID courseId, String teacherEmail) {
        Course course = courseService.requireOwnedCourse(courseId, teacherEmail);
        return courseRows(course.getId());
    }

    @Transactional(readOnly = true)
    public StudentAttendanceReport createStudentReport(String studentEmail) {
        var student = userRepository.findByEmailAndRole(studentEmail, UserRole.STUDENT)
                .orElseThrow(ResourceNotFoundException::new);
        List<StudentCourseAttendanceRow> courseRows =
                reportRepository.findStudentCourseAttendance(student.getId(), clock.instant());
        Map<UUID, List<StudentAttendanceReport.MarkedSession>> markedSessions = new HashMap<>();
        for (StudentMarkedSessionRow row : reportRepository.findStudentMarkedSessions(student.getId())) {
            markedSessions.computeIfAbsent(row.getCourseId(), ignored -> new ArrayList<>())
                    .add(new StudentAttendanceReport.MarkedSession(
                            row.getSessionId(), row.getTitle(), row.getMarkedAt()));
        }

        List<StudentAttendanceReport.CourseAttendance> courses = courseRows.stream()
                .map(row -> new StudentAttendanceReport.CourseAttendance(
                        row.getCourseId(), row.getCourseCode(), row.getCourseName(),
                        row.getAttended(), row.getTotalEndedSessions(),
                        percentage(row.getAttended(), row.getTotalEndedSessions()),
                        markedSessions.getOrDefault(row.getCourseId(), List.of())))
                .toList();
        return new StudentAttendanceReport(courses);
    }

    private List<CourseStudentReport> courseRows(UUID courseId) {
        return reportRepository.findCourseStudentAttendance(courseId, clock.instant()).stream()
                .map(row -> new CourseStudentReport(row.getStudentId(), row.getStudentName(),
                        row.getStudentEmail(), row.getAttended(), row.getTotalEndedSessions(),
                        percentage(row.getAttended(), row.getTotalEndedSessions())))
                .toList();
    }

    private double percentage(long attended, long totalEndedSessions) {
        if (totalEndedSessions == 0) {
            return 0.0;
        }
        return Math.min(100.0, Math.round(Math.min(attended, totalEndedSessions) * 1000.0
                / totalEndedSessions) / 10.0);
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
