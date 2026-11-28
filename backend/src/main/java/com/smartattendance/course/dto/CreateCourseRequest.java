package com.smartattendance.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCourseRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 160) String name
) {
}
