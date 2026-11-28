package com.smartattendance.attendance.controller;

import com.smartattendance.attendance.dto.AttendanceResponse;
import com.smartattendance.attendance.dto.MarkAttendanceRequest;
import com.smartattendance.attendance.dto.QrTokenResponse;
import com.smartattendance.attendance.dto.SessionAttendanceResponse;
import com.smartattendance.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions/{sessionId}")
public class AttendanceController {
    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/qr")
    @PreAuthorize("hasRole('TEACHER')")
    public QrTokenResponse issueQrToken(@PathVariable UUID sessionId, Authentication authentication) {
        return attendanceService.issueQrToken(sessionId, authentication.getName());
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasRole('TEACHER')")
    public List<SessionAttendanceResponse> listAttendance(@PathVariable UUID sessionId,
                                                          Authentication authentication) {
        return attendanceService.listAttendance(sessionId, authentication.getName());
    }

    @PostMapping("/attendance")
    @PreAuthorize("hasRole('STUDENT')")
    public AttendanceResponse markAttendance(@PathVariable UUID sessionId,
                                             @Valid @RequestBody MarkAttendanceRequest request,
                                             Authentication authentication) {
        return attendanceService.markAttendance(sessionId, request, authentication.getName());
    }
}
