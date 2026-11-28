package com.uge.dailytrip.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoUtilsTest {

    @Test
    void calculateDistanceMatchesKnownValue() {
        double distance = GeoUtils.calculateDistance(48.8566, 2.3522, 51.5074, -0.1278);
        assertEquals(343.5, distance, 1.0); // Paris -> Londres ~343km
    }

    @Test
    void isWithinRadiusUsesDistanceCalculation() {
        assertTrue(GeoUtils.isWithinRadius(48.8566, 2.3522, 48.8600, 2.3300, 5.0));
    }

    @Test
    void calculateTravelTimeUsesWalkingSpeed() {
        double minutes = GeoUtils.calculateTravelTime(48.8566, 2.3522, 48.8666, 2.3522);
        assertEquals(13.3, minutes, 0.5);
    }
}


