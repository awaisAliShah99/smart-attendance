package com.smartattendance.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnrollByCourseCodeRequest(
        @NotBlank @Size(max = 32) String courseCode
) {
}
