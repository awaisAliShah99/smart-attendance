package com.smartattendance.session.dto;

import com.smartattendance.session.domain.ClassSession;

import java.time.Instant;
import java.util.UUID;

public record ClassSessionResponse(UUID id, UUID courseId, String title, Instant startsAt, Instant endsAt,
                                   double latitude, double longitude, int radiusMeters) {
    public static ClassSessionResponse from(ClassSession session) {
        return new ClassSessionResponse(session.getId(), session.getCourse().getId(), session.getTitle(),
                session.getStartsAt(), session.getEndsAt(), session.getLatitude(), session.getLongitude(),
                session.getRadiusMeters());
    }
}
