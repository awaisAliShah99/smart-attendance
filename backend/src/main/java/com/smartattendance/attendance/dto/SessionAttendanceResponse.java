package com.smartattendance.attendance.dto;

import com.smartattendance.attendance.domain.Attendance;

import java.time.Instant;
import java.util.UUID;

public record SessionAttendanceResponse(UUID studentId, String studentName, String studentEmail,
                                        Instant markedAt, double distanceMeters) {
    public static SessionAttendanceResponse from(Attendance attendance) {
        return new SessionAttendanceResponse(attendance.getStudent().getId(),
                attendance.getStudent().getName(), attendance.getStudent().getEmail(),
                attendance.getMarkedAt(), attendance.getDistanceMeters());
    }
}
