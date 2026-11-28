package com.smartattendance.attendance.service;

public class AttendanceRejectedException extends RuntimeException {
    public AttendanceRejectedException() {
        super("Attendance could not be recorded.");
    }
}
