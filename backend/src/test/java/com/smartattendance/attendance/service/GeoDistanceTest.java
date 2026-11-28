package com.smartattendance.attendance.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoDistanceTest {
    @Test
    void calculatesKnownLondonToParisDistanceWithinOneHundredMeters() {
        double distance = GeoDistance.haversineMeters(51.5074, -0.1278, 48.8584, 2.2945);

        assertThat(distance).isCloseTo(341_291.0, within(1.0));
    }

    @Test
    void returnsZeroForTheSameCoordinates() {
        assertThat(GeoDistance.haversineMeters(40.7128, -74.0060, 40.7128, -74.0060))
                .isZero();
    }
}
