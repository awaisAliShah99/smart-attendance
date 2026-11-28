package com.smartattendance.report.controller;

import com.smartattendance.report.service.CourseReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/report")
public class CourseReportController {
    private static final MediaType JSON = MediaType.APPLICATION_JSON;
    private static final MediaType CSV_UTF_8 = MediaType.parseMediaType("text/csv; charset=UTF-8");
    private static final String REPORT_FILENAME = "course-attendance-report.csv";

    private final CourseReportService courseReportService;

    public CourseReportController(CourseReportService courseReportService) {
        this.courseReportService = courseReportService;
    }

    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<?> getReport(@PathVariable UUID courseId, Authentication authentication,
                                       @RequestHeader(value = HttpHeaders.ACCEPT, required = false) String accept) {
        if (accept == null || MediaType.parseMediaTypes(accept).stream()
                .anyMatch(mediaType -> mediaType.isCompatibleWith(JSON))) {
            return ResponseEntity.ok()
                    .contentType(JSON)
                    .body(courseReportService.createJsonReport(courseId, authentication.getName()));
        }
        return ResponseEntity.ok()
                .contentType(CSV_UTF_8)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + REPORT_FILENAME + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(courseReportService.createReport(courseId, authentication.getName()));
    }
}
