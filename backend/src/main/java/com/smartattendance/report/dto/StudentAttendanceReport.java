package com.smartattendance.report.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StudentAttendanceReport(List<CourseAttendance> courses) {
    public record CourseAttendance(UUID courseId, String courseCode, String courseName,
                                   long attended, long totalEndedSessions, double percentage,
                                   List<MarkedSession> markedSessions) {
    }

    public record MarkedSession(UUID sessionId, String title, Instant markedAt) {
    }
}
