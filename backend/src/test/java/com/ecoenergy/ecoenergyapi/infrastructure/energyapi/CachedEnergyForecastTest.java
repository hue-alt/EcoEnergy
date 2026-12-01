package com.ecoenergy.ecoenergyapi.infrastructure.energyapi;

import com.ecoenergy.ecoenergyapi.domain.energy.EnergyForecast;
import com.ecoenergy.ecoenergyapi.domain.energy.ForecastData;
import com.ecoenergy.ecoenergyapi.domain.energy.FuelType;
import com.ecoenergy.ecoenergyapi.domain.energy.OneInterval;
import com.ecoenergy.ecoenergyapi.domain.energy.TimeInterval;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import com.github.benmanes.caffeine.cache.Ticker;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class CachedEnergyForecastTest {

    private static class FakeTicker implements Ticker {
        private long nanos;

        @Override
        public long read() {
            return nanos;
        }

        public void advanceMinutes(long minutes) {
            nanos += TimeUnit.MINUTES.toNanos(minutes);
        }
    }

    private static class StubForecast implements EnergyForecast {
        private final List<OneInterval> intervals;
        private boolean shouldFail;
        private int calls;

        private StubForecast(List<OneInterval> intervals) {
            this.intervals = intervals;
        }

        @Override
        public ForecastData getForecast(Instant from, Instant to) {
            calls++;
            if (shouldFail) {
                throw new ExternalForecastUnavailableException("Upstream 500");
            }
            return new ForecastData(intervals, false);
        }
    }

    private static List<OneInterval> sampleIntervals() {
        Instant start = Instant.parse("2026-12-01T10:00:00Z");
        OneInterval slot = new OneInterval(new TimeInterval(start, start.plusSeconds(1800)), Map.of(FuelType.WIND, 75.0, FuelType.GAS, 25.0));
        return List.of(slot);
    }

    @Test
    public void shouldServeFreshCacheWithinTtlAndRefreshAfterExpiry() {
        FakeTicker ticker = new FakeTicker();
        StubForecast stub = new StubForecast(sampleIntervals());
        CachedEnergyForecast provider = new CachedEnergyForecast(stub, Duration.ofMinutes(15), ticker);
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-02T00:00:00Z");

        ForecastData first = provider.getForecast(from, to);
        ForecastData second = provider.getForecast(from, to);
        assertFalse(first.cache());
        assertFalse(second.cache());
        assertEquals(1, stub.calls);

        ticker.advanceMinutes(16);
        ForecastData refreshed = provider.getForecast(from, to);
        assertFalse(refreshed.cache());
        assertEquals(2, stub.calls);
    }

    @Test
    public void shouldUseBackupDataAfterFailureAndFallbackToLastKnownIntervals() {
        FakeTicker ticker = new FakeTicker();
        List<OneInterval> intervals = sampleIntervals();
        StubForecast stub = new StubForecast(intervals);
        CachedEnergyForecast provider = new CachedEnergyForecast(stub, Duration.ofMinutes(15), ticker);
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-02T00:00:00Z");

        ForecastData initial = provider.getForecast(from, to);
        assertFalse(initial.cache());

        ticker.advanceMinutes(16);
        stub.shouldFail = true;

        ForecastData backupExactKey = provider.getForecast(from, to);
        assertTrue(backupExactKey.cache());
        assertEquals(intervals, backupExactKey.intervals());

        Instant shiftedFrom = Instant.parse("2026-12-01T10:05:00Z");
        ForecastData backupOtherKey = provider.getForecast(shiftedFrom, to);
        assertTrue(backupOtherKey.cache());
        assertEquals(intervals, backupOtherKey.intervals());
    }

    @Test
    public void shouldRethrowOnColdStartFailureAndRejectInvalidArguments() {
        FakeTicker ticker = new FakeTicker();
        StubForecast coldFailing = new StubForecast(sampleIntervals());
        coldFailing.shouldFail = true;
        CachedEnergyForecast coldProvider = new CachedEnergyForecast(coldFailing, Duration.ofMinutes(15), ticker);
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-02T00:00:00Z");

        try {
            coldProvider.getForecast(from, to);
            fail("Expected ExternalForecastUnavailableException");
        } catch (ExternalForecastUnavailableException ignored) {
        }

        try {
            new CachedEnergyForecast(null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        try {
            coldProvider.getForecast(from, from);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }
}
