package com.ecoenergy.ecoenergyapi.domain.energy;

import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ChargingWindowFinderTest {

    private static final ZoneId UK_ZONE = ZoneId.of("Europe/London");

    private static OneInterval slot(String isoFrom, double cleanPercentage) {
        Instant from = Instant.parse(isoFrom);
        TimeInterval time = new TimeInterval(from, from.plusSeconds(1800));
        return new OneInterval(time, Map.of(FuelType.WIND, cleanPercentage, FuelType.GAS, 100.0 - cleanPercentage));
    }

    @Test
    public void shouldRejectNullConstructorArgumentsAndInvalidDurations() {
        FakeEnergyForecast fake = new FakeEnergyForecast(List.of(), false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);

        try {
            new ChargingWindowFinder(null, clock);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        try {
            new ChargingWindowFinder(fake, null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        ChargingWindowFinder finder = new ChargingWindowFinder(fake, clock);
        try {
            finder.findBestWindow(0);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.INVALID_CHARGING_HOURS, ex.getErrorcode());
        }

        try {
            finder.findBestWindow(7);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.INVALID_CHARGING_HOURS, ex.getErrorcode());
        }
    }

    @Test
    public void shouldFindThreeHourWindowCrossingMidnightWithFullTwoDaysCoverage() {
        Instant clockNow = Instant.parse("2026-12-01T20:00:00Z");
        Instant end = Instant.parse("2026-12-03T00:00:00Z");
        List<OneInterval> intervals = new ArrayList<>();
        for (Instant cursor = clockNow; cursor.isBefore(end); cursor = cursor.plusSeconds(1800)) {
            boolean inBest = !cursor.isBefore(Instant.parse("2026-12-01T23:00:00Z")) && cursor.isBefore(Instant.parse("2026-12-02T02:00:00Z"));
            double clean = inBest ? 90.0 : 35.0;
            intervals.add(slot(cursor.toString(), clean));
        }
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        ChargingWindowFinder finder = new ChargingWindowFinder(fake, Clock.fixed(clockNow, UK_ZONE));

        ChargingWindowResult result = finder.findBestWindow(3);

        assertEquals(Instant.parse("2026-12-01T23:00:00Z"), result.start());
        assertEquals(Instant.parse("2026-12-02T02:00:00Z"), result.end());
        assertEquals(3, result.timeframe());
        assertEquals(90.0, result.cleanenergypercentage());
        assertFalse(result.partialdata());
    }

    @Test
    public void shouldSkipWindowContainingGapAndPickNextContinuousWindow() {
        List<OneInterval> intervals = List.of(slot("2026-12-01T12:30:00Z", 80.0), slot("2026-12-01T10:00:00Z", 95.0), slot("2026-12-01T10:30:00Z", 95.0), slot("2026-12-01T11:30:00Z", 95.0), slot("2026-12-01T12:00:00Z", 95.0), slot("2026-12-01T13:00:00Z", 80.0));
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);
        ChargingWindowFinder finder = new ChargingWindowFinder(fake, clock);

        ChargingWindowResult result = finder.findBestWindow(2);

        assertEquals(Instant.parse("2026-12-01T11:30:00Z"), result.start());
        assertEquals(Instant.parse("2026-12-01T13:30:00Z"), result.end());
        assertEquals(2, result.timeframe());
        assertEquals(87.5, result.cleanenergypercentage());
        assertTrue(result.partialdata());
    }

    @Test
    public void shouldThrowWhenGapsBreakEveryCandidateWindow() {
        List<OneInterval> gapped = List.of(slot("2026-12-01T10:00:00Z", 90.0), slot("2026-12-01T10:30:00Z", 90.0), slot("2026-12-01T11:30:00Z", 90.0), slot("2026-12-01T12:00:00Z", 90.0));
        FakeEnergyForecast fake = new FakeEnergyForecast(gapped, false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);
        ChargingWindowFinder finder = new ChargingWindowFinder(fake, clock);

        try {
            finder.findBestWindow(2);
            fail("Expected ExternalForecastUnavailableException");
        } catch (ExternalForecastUnavailableException ex) {
            assertEquals(ErrorCodes.FORECAST_UNAVAILABLE, ex.getErrorcode());
        }
    }

    @Test
    public void shouldPreferEarlierWindowOnTieAndMarkPartialOnStaleCache() {
        List<OneInterval> intervals = List.of(slot("2026-12-01T10:00:00Z", 80.0), slot("2026-12-01T10:30:00Z", 80.0), slot("2026-12-01T14:00:00Z", 80.0), slot("2026-12-01T14:30:00Z", 80.0));
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, true);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);
        ChargingWindowFinder finder = new ChargingWindowFinder(fake, clock);

        ChargingWindowResult result = finder.findBestWindow(1);

        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), result.start());
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), result.end());
        assertEquals(80.0, result.cleanenergypercentage());
        assertTrue(result.partialdata());
    }

    @Test
    public void shouldIgnoreSlotsBeforeNowAndBeyondSecondDay() {
        List<OneInterval> intervals = List.of(slot("2026-12-01T09:00:00Z", 100.0), slot("2026-12-01T09:30:00Z", 100.0), slot("2026-12-01T10:00:00Z", 50.0), slot("2026-12-01T10:30:00Z", 60.0), slot("2026-12-03T00:00:00Z", 100.0), slot("2026-12-03T00:30:00Z", 100.0));
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);
        ChargingWindowFinder finder = new ChargingWindowFinder(fake, clock);

        ChargingWindowResult result = finder.findBestWindow(1);

        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), result.start());
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), result.end());
        assertEquals(55.0, result.cleanenergypercentage());
    }
}
