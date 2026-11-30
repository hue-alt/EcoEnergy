package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ForecastDataTest {

    private static OneInterval sampleInterval() {
        TimeInterval interval = new TimeInterval(Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T10:30:00Z"));
        return new OneInterval(interval, Map.of(FuelType.WIND, 50.0, FuelType.GAS, 50.0));
    }

    @Test
    public void shouldCreateValidForecastDataAndAllowEmptyList() {
        ForecastData empty = new ForecastData(List.of(), false);
        ForecastData stale = new ForecastData(List.of(sampleInterval()), true);

        assertTrue(empty.intervals().isEmpty());
        assertFalse(empty.cache());
        assertEquals(1, stale.intervals().size());
        assertTrue(stale.cache());
    }

    @Test
    public void shouldRejectNullList() {
        try {
            new ForecastData(null, false);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Test
    public void shouldDefensivelyCopyAndKeepIntervalsUnmodifiable() {
        List<OneInterval> mutable = new ArrayList<>();
        mutable.add(sampleInterval());
        ForecastData data = new ForecastData(mutable, false);

        mutable.clear();

        assertEquals(1, data.intervals().size());
        try {
            data.intervals().add(sampleInterval());
            fail("Expected UnsupportedOperationException");
        } catch (UnsupportedOperationException ignored) {
        }
    }
}
