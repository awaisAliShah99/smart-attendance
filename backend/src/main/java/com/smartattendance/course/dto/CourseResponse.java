package com.smartattendance.course.dto;

import com.smartattendance.course.domain.Course;

import java.util.UUID;

public record CourseResponse(UUID id, String code, String name, UUID teacherId) {
    public static CourseResponse from(Course course) {
        return new CourseResponse(course.getId(), course.getCode(), course.getName(), course.getTeacher().getId());
    }
}
