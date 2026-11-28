package com.smartattendance.common.error;

import com.smartattendance.auth.service.EmailAlreadyRegisteredException;
import com.smartattendance.attendance.service.AttendanceAlreadyMarkedException;
import com.smartattendance.attendance.service.AttendanceRejectedException;
import com.smartattendance.attendance.service.SessionNotActiveException;
import com.smartattendance.attendance.controller.AttendanceController;
import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.enrollment.service.DuplicateEnrollmentException;
import com.smartattendance.user.service.UserAlreadyExistsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid email or password."));
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateEmail(EmailAlreadyRegisteredException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleExistingUser(UserAlreadyExistsException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(DuplicateEnrollmentException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateEnrollment(DuplicateEnrollmentException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(AttendanceAlreadyMarkedException.class)
    public ResponseEntity<Map<String, String>> handleAlreadyMarked(AttendanceAlreadyMarkedException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(AttendanceRejectedException.class)
    public ResponseEntity<Map<String, String>> handleAttendanceRejected(AttendanceRejectedException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "Attendance could not be recorded."));
    }

    @ExceptionHandler(SessionNotActiveException.class)
    public ResponseEntity<Map<String, String>> handleSessionNotActive(SessionNotActiveException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ResourceNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException exception) {
        if (exception.getParameter().getContainingClass().equals(AttendanceController.class)) {
            LOGGER.warn("Attendance rejected: invalid_request");
            return ResponseEntity.badRequest().body(Map.of("error", "Attendance could not be recorded."));
        }
        return ResponseEntity.badRequest().body(Map.of("error", "Request validation failed."));
    }
}
