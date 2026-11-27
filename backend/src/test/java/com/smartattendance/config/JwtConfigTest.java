package com.smartattendance.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class JwtConfigTest {

    @Test
    void rejectsMissingOrTooShortSecretWithClearMessage() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new JwtConfig(""))
                .withMessage("JWT_SECRET must be set and contain at least 32 UTF-8 bytes.");
        assertThatIllegalStateException()
                .isThrownBy(() -> new JwtConfig("short"))
                .withMessage("JWT_SECRET must be set and contain at least 32 UTF-8 bytes.");
    }
}
