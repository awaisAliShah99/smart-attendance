package com.smartattendance.session.controller;

import com.smartattendance.session.dto.ClassSessionResponse;
import com.smartattendance.session.dto.CreateSessionRequest;
import com.smartattendance.session.service.ClassSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/sessions")
public class ClassSessionController {
    private final ClassSessionService classSessionService;

    public ClassSessionController(ClassSessionService classSessionService) {
        this.classSessionService = classSessionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassSessionResponse createSession(@PathVariable UUID courseId,
                                             @Valid @RequestBody CreateSessionRequest request,
                                             Authentication authentication) {
        return classSessionService.createSession(courseId, request, authentication.getName());
    }

    @GetMapping
    public List<ClassSessionResponse> listSessions(@PathVariable UUID courseId, Authentication authentication) {
        return classSessionService.listSessions(courseId, authentication.getName());
    }
}
