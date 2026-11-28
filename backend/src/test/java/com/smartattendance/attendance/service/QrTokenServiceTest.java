package com.smartattendance.attendance.service;

import com.smartattendance.attendance.dto.QrTokenResponse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrTokenServiceTest {
    private static final String QR_SECRET = "unit-test-qr-secret-with-at-least-32-bytes";
    private static final String JWT_SECRET = "unit-test-jwt-secret-with-at-least-32-bytes";
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @Test
    void issuesSignedTokenBoundToSessionAndExpiresInThirtySeconds() {
        MutableClock clock = new MutableClock(NOW);
        QrTokenService service = new QrTokenService(QR_SECRET, JWT_SECRET, clock);
        UUID sessionId = UUID.randomUUID();

        QrTokenResponse issued = service.issue(sessionId);
        QrTokenClaims claims = service.verify(issued.token());

        assertThat(claims.sessionId()).isEqualTo(sessionId);
        assertThat(claims.expiresAt()).isEqualTo(NOW.plusSeconds(30));
        assertThat(issued.expiresAt()).isEqualTo(claims.expiresAt());
    }

    @Test
    void rejectsTamperedSignatureAndExpiredToken() {
        MutableClock clock = new MutableClock(NOW);
        QrTokenService service = new QrTokenService(QR_SECRET, JWT_SECRET, clock);
        String token = service.issue(UUID.randomUUID()).token();
        int separator = token.indexOf('.');
        char replacement = token.charAt(separator + 1) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, separator + 1) + replacement + token.substring(separator + 2);

        assertThatThrownBy(() -> service.verify(tampered))
                .isInstanceOf(QrTokenVerificationException.class)
                .extracting(exception -> ((QrTokenVerificationException) exception).getReason())
                .isEqualTo(QrTokenVerificationException.Reason.INVALID_SIGNATURE);

        clock.setInstant(NOW.plusSeconds(30));
        assertThatThrownBy(() -> service.verify(token))
                .isInstanceOf(QrTokenVerificationException.class)
                .extracting(exception -> ((QrTokenVerificationException) exception).getReason())
                .isEqualTo(QrTokenVerificationException.Reason.EXPIRED);
    }

    @Test
    void rejectsMissingShortAndJwtReuseSecrets() {
        MutableClock clock = new MutableClock(NOW);
        assertThatIllegalStateException()
                .isThrownBy(() -> new QrTokenService("", JWT_SECRET, clock))
                .withMessage("QR_SECRET must be set, contain at least 32 UTF-8 bytes, and differ from JWT_SECRET.");
        assertThatIllegalStateException()
                .isThrownBy(() -> new QrTokenService("short", JWT_SECRET, clock))
                .withMessage("QR_SECRET must be set, contain at least 32 UTF-8 bytes, and differ from JWT_SECRET.");
        assertThatIllegalStateException()
                .isThrownBy(() -> new QrTokenService(JWT_SECRET, JWT_SECRET, clock))
                .withMessage("QR_SECRET must be set, contain at least 32 UTF-8 bytes, and differ from JWT_SECRET.");
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> instant;

        private MutableClock(Instant instant) {
            this.instant = new AtomicReference<>(instant);
        }

        private void setInstant(Instant value) {
            instant.set(value);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant.get(), zone);
        }

        @Override
        public Instant instant() {
            return instant.get();
        }
    }
}
