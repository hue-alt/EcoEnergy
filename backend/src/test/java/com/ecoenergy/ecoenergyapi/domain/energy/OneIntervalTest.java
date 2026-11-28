package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class OneIntervalTest {
    private static TimeInterval sampleInterval() {
        return new TimeInterval(Instant.parse("2026-06-01T10:00:00Z"), Instant.parse("2026-06-01T10:30:00Z"));
    }

    private static void expectInvalidOneInterval(TimeInterval timeInterval, Map<FuelType, Double> mix) {
        try {
            new OneInterval(timeInterval, mix);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertFalse(e.getMessage().isBlank());
        }
    }

    @Test
    public void shouldSumOnlyCleanFuelPercentages() {
        Map<FuelType, Double> mix = Map.of(FuelType.WIND, 40.0, FuelType.SOLAR, 15.5, FuelType.NUCLEAR, 10.0, FuelType.GAS, 24.5, FuelType.COAL, 10.0);
        OneInterval interval = new OneInterval(sampleInterval(), mix);
        double cleanPercentage = interval.cleanEnergyPercentage();
        assertEquals(65.5, cleanPercentage);
    }

    @Test
    public void shouldReturnZeroCleanEnergyWhenEmptyOrNoCleanFuels() {
        OneInterval empty = new OneInterval(sampleInterval(), Map.of());
        OneInterval fossilOnly = new OneInterval(sampleInterval(), Map.of(FuelType.GAS, 70.0, FuelType.COAL, 30.0));
        assertEquals(0.0, empty.cleanEnergyPercentage());
        assertEquals(0.0, fossilOnly.cleanEnergyPercentage());
    }

    @Test
    public void shouldReturnPercentageForFuelOrZeroWhenMissingOrNull() {
        OneInterval interval = new OneInterval(sampleInterval(), Map.of(FuelType.SOLAR, 18.25, FuelType.WIND, 41.75));
        assertEquals(18.25, interval.percentageFor(FuelType.SOLAR));
        assertEquals(0.0, interval.percentageFor(FuelType.HYDRO));
        assertEquals(0.0, interval.percentageFor(null));
    }

    @Test
    public void shouldRejectNullIntervalOrNullMap() {
        TimeInterval timeInterval = sampleInterval();
        Map<FuelType, Double> emptyMap = Map.of();
        expectInvalidOneInterval(null, emptyMap);
        expectInvalidOneInterval(timeInterval, null);
    }

    @Test
    public void shouldRejectNullKeysAndNullValuesInMap() {
        TimeInterval timeInterval = sampleInterval();
        Map<FuelType, Double> withNullKey = new HashMap<>();
        withNullKey.put(null, 20.0);
        Map<FuelType, Double> withNullValue = new HashMap<>();
        withNullValue.put(FuelType.WIND, null);
        expectInvalidOneInterval(timeInterval, withNullKey);
        expectInvalidOneInterval(timeInterval, withNullValue);
    }

    @Test
    public void shouldRejectNegativeOrNonFinitePercentages() {
        TimeInterval timeInterval = sampleInterval();
        double[] invalidValues = {-0.01, -50.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalidPercentage : invalidValues) {
            expectInvalidOneInterval(timeInterval, Map.of(FuelType.WIND, invalidPercentage));
        }
    }

    @Test
    public void shouldAllowZeroPercentage() {
        OneInterval interval = new OneInterval(sampleInterval(), Map.of(FuelType.SOLAR, 0.0));
        assertEquals(0.0, interval.percentageFor(FuelType.SOLAR));
    }

    @Test
    public void shouldDefensivelyCopyAndExposeUnmodifiableMap() {
        Map<FuelType, Double> mutableMix = new HashMap<>();
        mutableMix.put(FuelType.WIND, 50.0);
        OneInterval interval = new OneInterval(sampleInterval(), mutableMix);
        mutableMix.put(FuelType.WIND, 10.0);
        mutableMix.put(FuelType.SOLAR, 30.0);
        assertEquals(50.0, interval.percentageFor(FuelType.WIND));
        assertEquals(0.0, interval.percentageFor(FuelType.SOLAR));
        try {
            interval.fuelusepercentage().put(FuelType.GAS, 5.0);
            fail("Expected UnsupportedOperationException");
        } catch (UnsupportedOperationException ignored) {
        }
    }
}
