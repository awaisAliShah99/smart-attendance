package com.smartattendance.attendance.service;

public class SessionNotActiveException extends RuntimeException {
    public SessionNotActiveException() {
        super("The class session is not active.");
    }
}
