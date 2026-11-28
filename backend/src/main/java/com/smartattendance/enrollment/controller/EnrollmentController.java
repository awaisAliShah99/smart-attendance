package com.smartattendance.enrollment.controller;

import com.smartattendance.enrollment.dto.EnrollmentResponse;
import com.smartattendance.enrollment.dto.StudentResponse;
import com.smartattendance.enrollment.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}")
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@PathVariable UUID courseId, Authentication authentication) {
        return enrollmentService.enroll(courseId, authentication.getName());
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('TEACHER')")
    public List<StudentResponse> listStudents(@PathVariable UUID courseId, Authentication authentication) {
        return enrollmentService.listStudents(courseId, authentication.getName());
    }
}
