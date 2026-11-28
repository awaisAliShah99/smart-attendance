package com.smartattendance.attendance.dto;

import com.smartattendance.attendance.domain.Attendance;

import java.time.Instant;
import java.util.UUID;

public record AttendanceResponse(UUID id, UUID sessionId, Instant markedAt, double distanceMeters) {
    public static AttendanceResponse from(Attendance attendance) {
        return new AttendanceResponse(attendance.getId(), attendance.getSession().getId(),
                attendance.getMarkedAt(), attendance.getDistanceMeters());
    }
}
