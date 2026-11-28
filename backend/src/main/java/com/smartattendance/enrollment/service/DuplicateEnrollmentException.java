package com.smartattendance.enrollment.service;

public class DuplicateEnrollmentException extends RuntimeException {
    public DuplicateEnrollmentException() {
        super("Student is already enrolled in this course.");
    }
}
