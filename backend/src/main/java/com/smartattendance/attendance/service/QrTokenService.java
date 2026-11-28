package com.smartattendance.attendance.service;

import com.smartattendance.attendance.dto.QrTokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class QrTokenService {
    private static final long TOKEN_LIFETIME_SECONDS = 30;
    private static final String CONFIGURATION_ERROR =
            "QR_SECRET must be set, contain at least 32 UTF-8 bytes, and differ from JWT_SECRET.";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] secretBytes;
    private final Clock clock;

    public QrTokenService(@Value("${QR_SECRET:}") String qrSecret,
                          @Value("${JWT_SECRET:}") String jwtSecret,
                          Clock clock) {
        byte[] candidate = qrSecret.getBytes(StandardCharsets.UTF_8);
        if (candidate.length < 32 || qrSecret.equals(jwtSecret)) {
            throw new IllegalStateException(CONFIGURATION_ERROR);
        }
        this.secretBytes = candidate;
        this.clock = clock;
    }

    public QrTokenResponse issue(UUID sessionId) {
        Instant expiresAt = Instant.now(clock).plusSeconds(TOKEN_LIFETIME_SECONDS);
        String payload = "v1:" + sessionId + ":" + expiresAt.toEpochMilli();
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String token = encodedPayload + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(sign(encodedPayload));
        return new QrTokenResponse(token, expiresAt);
    }

    public QrTokenClaims verify(String token) {
        if (token == null) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.MALFORMED);
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.MALFORMED);
        }

        byte[] suppliedSignature;
        byte[] payloadBytes;
        try {
            suppliedSignature = Base64.getUrlDecoder().decode(parts[1]);
            payloadBytes = Base64.getUrlDecoder().decode(parts[0]);
        } catch (IllegalArgumentException exception) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.MALFORMED);
        }
        if (!MessageDigest.isEqual(sign(parts[0]), suppliedSignature)) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.INVALID_SIGNATURE);
        }

        String[] claims = new String(payloadBytes, StandardCharsets.UTF_8).split(":", -1);
        if (claims.length != 3 || !"v1".equals(claims[0])) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.INVALID_CLAIMS);
        }
        try {
            UUID sessionId = UUID.fromString(claims[1]);
            Instant expiresAt = Instant.ofEpochMilli(Long.parseLong(claims[2]));
            if (!expiresAt.isAfter(Instant.now(clock))) {
                throw new QrTokenVerificationException(QrTokenVerificationException.Reason.EXPIRED);
            }
            return new QrTokenClaims(sessionId, expiresAt);
        } catch (IllegalArgumentException exception) {
            throw new QrTokenVerificationException(QrTokenVerificationException.Reason.INVALID_CLAIMS);
        }
    }

    private byte[] sign(String encodedPayload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            return mac.doFinal(encodedPayload.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable.", exception);
        }
    }
}
