package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

public class ChargingWindowResultTest {

    private static void expectInvalidResult(Instant start, Instant end, int duration) {
        try {
            new ChargingWindowResult(start, end, duration, 60.0, false);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Test
    public void shouldCreateValidChargingWindowResult() {
        Instant start = Instant.parse("2026-12-01T22:00:00Z");
        Instant end = Instant.parse("2026-12-02T01:00:00Z");

        ChargingWindowResult result = new ChargingWindowResult(start, end, 3, 78.5, false);

        assertEquals(start, result.start());
        assertEquals(end, result.end());
        assertEquals(3, result.timeframe());
        assertEquals(78.5, result.cleanenergypercentage());
        assertFalse(result.partialdata());
    }

    @Test
    public void shouldRejectInvalidBoundsAndDurationsOutsideOneToSix() {
        Instant start = Instant.parse("2026-12-01T10:00:00Z");
        Instant end = Instant.parse("2026-12-01T12:00:00Z");

        expectInvalidResult(null, end, 2);
        expectInvalidResult(start, null, 2);
        expectInvalidResult(start, start, 2);
        expectInvalidResult(end, start, 2);
        expectInvalidResult(start, end, 0);
        expectInvalidResult(start, end, 7);
    }
}
