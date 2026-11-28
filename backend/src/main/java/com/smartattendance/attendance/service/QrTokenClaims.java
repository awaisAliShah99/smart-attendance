package com.smartattendance.attendance.service;

import java.time.Instant;
import java.util.UUID;

public record QrTokenClaims(UUID sessionId, Instant expiresAt) {
}
