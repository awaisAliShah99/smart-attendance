package com.smartattendance.report.dto;

import java.util.UUID;

public record CourseStudentReport(UUID studentId, String studentName, String studentEmail,
                                  long attended, long totalEndedSessions, double percentage) {
}
