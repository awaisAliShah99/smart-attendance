package com.smartattendance.enrollment.dto;

import com.smartattendance.user.domain.User;

import java.util.UUID;

public record StudentResponse(UUID id, String name, String email) {
    public static StudentResponse from(User student) {
        return new StudentResponse(student.getId(), student.getName(), student.getEmail());
    }
}
