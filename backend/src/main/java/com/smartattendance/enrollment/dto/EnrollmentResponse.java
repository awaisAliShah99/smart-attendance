package com.smartattendance.enrollment.dto;

import com.smartattendance.enrollment.domain.Enrollment;

import java.util.UUID;

public record EnrollmentResponse(UUID id, UUID courseId, UUID studentId) {
    public static EnrollmentResponse from(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getId(), enrollment.getCourse().getId(),
                enrollment.getStudent().getId());
    }
}
