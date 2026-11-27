package com.smartattendance.auth.dto;

import java.util.UUID;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserSummary user) {
    public record UserSummary(UUID id, String name, String email, String role) {
    }
}
