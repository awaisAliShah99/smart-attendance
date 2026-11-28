package com.smartattendance.report.controller;

import com.smartattendance.report.dto.StudentAttendanceReport;
import com.smartattendance.report.service.CourseReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/attendance")
public class StudentAttendanceReportController {
    private final CourseReportService courseReportService;

    public StudentAttendanceReportController(CourseReportService courseReportService) {
        this.courseReportService = courseReportService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public StudentAttendanceReport getAttendance(Authentication authentication) {
        return courseReportService.createStudentReport(authentication.getName());
    }
}
