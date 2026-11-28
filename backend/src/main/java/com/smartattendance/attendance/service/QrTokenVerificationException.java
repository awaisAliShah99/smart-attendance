package com.smartattendance.attendance.service;

public class QrTokenVerificationException extends RuntimeException {
    public enum Reason {
        MALFORMED,
        INVALID_SIGNATURE,
        EXPIRED,
        INVALID_CLAIMS
    }

    private final Reason reason;

    public QrTokenVerificationException(Reason reason) {
        super("QR token verification failed.");
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
