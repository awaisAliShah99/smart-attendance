package com.smartattendance.report.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ReportRepository extends Repository<com.smartattendance.attendance.domain.Attendance, UUID> {
    @Query(value = """
            SELECT u.id AS "studentId", u.name AS "studentName", u.email AS "studentEmail",
                   COUNT(DISTINCT CASE WHEN a.id IS NOT NULL THEN s.id END) AS attended,
                   COUNT(DISTINCT s.id) AS "totalEndedSessions"
            FROM enrollments e
            JOIN users u ON u.id = e.student_id
            LEFT JOIN class_sessions s ON s.course_id = e.course_id AND s.ends_at < :now
            LEFT JOIN attendance a ON a.session_id = s.id AND a.student_id = e.student_id
            WHERE e.course_id = :courseId
            GROUP BY u.id, u.name, u.email
            ORDER BY u.name, u.id
            """, nativeQuery = true)
    List<CourseStudentAttendanceRow> findCourseStudentAttendance(
            @Param("courseId") UUID courseId, @Param("now") Instant now);

    @Query(value = """
            SELECT c.id AS "courseId", c.code AS "courseCode", c.name AS "courseName",
                   COUNT(DISTINCT CASE WHEN a.id IS NOT NULL THEN s.id END) AS attended,
                   COUNT(DISTINCT s.id) AS "totalEndedSessions"
            FROM enrollments e
            JOIN courses c ON c.id = e.course_id
            LEFT JOIN class_sessions s ON s.course_id = c.id AND s.ends_at < :now
            LEFT JOIN attendance a ON a.session_id = s.id AND a.student_id = e.student_id
            WHERE e.student_id = :studentId
            GROUP BY c.id, c.code, c.name
            ORDER BY c.code, c.id
            """, nativeQuery = true)
    List<StudentCourseAttendanceRow> findStudentCourseAttendance(
            @Param("studentId") UUID studentId, @Param("now") Instant now);

    @Query(value = """
            SELECT c.id AS "courseId", cs.id AS "sessionId",
                   cs.title AS title, a.marked_at AS "markedAt"
            FROM enrollments e
            JOIN courses c ON c.id = e.course_id
            JOIN attendance a ON a.student_id = e.student_id
            JOIN class_sessions cs ON cs.id = a.session_id AND cs.course_id = c.id
            WHERE e.student_id = :studentId
            ORDER BY c.code, cs.starts_at, cs.id
            """, nativeQuery = true)
    List<StudentMarkedSessionRow> findStudentMarkedSessions(@Param("studentId") UUID studentId);

    interface CourseStudentAttendanceRow {
        UUID getStudentId();

        String getStudentName();

        String getStudentEmail();

        long getAttended();

        long getTotalEndedSessions();
    }

    interface StudentCourseAttendanceRow {
        UUID getCourseId();

        String getCourseCode();

        String getCourseName();

        long getAttended();

        long getTotalEndedSessions();
    }

    interface StudentMarkedSessionRow {
        UUID getCourseId();

        UUID getSessionId();

        String getTitle();

        Instant getMarkedAt();
    }
}
