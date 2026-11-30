package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class EnergyReportCreatorTest {

    private static final ZoneId UK_ZONE = ZoneId.of("Europe/London");

    private static OneInterval intervalAt(Instant start, double wind, double solar, double gas) {
        TimeInterval slot = new TimeInterval(start, start.plusSeconds(1800));
        return new OneInterval(slot, Map.of(FuelType.WIND, wind, FuelType.SOLAR, solar, FuelType.GAS, gas));
    }

    private static void addConstantDay(List<OneInterval> target, LocalDate date, int slotsCount, double wind, double solar, double gas) {
        Instant dayStart = date.atStartOfDay(UK_ZONE).toInstant();
        for (int i = 0; i < slotsCount; i++) {
            target.add(intervalAt(dayStart.plusSeconds(i * 1800L), wind, solar, gas));
        }
    }

    @Test
    public void shouldRejectNullConstructorArguments() {
        FakeEnergyForecast fake = new FakeEnergyForecast(List.of(), false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), UK_ZONE);

        try {
            new EnergyReportCreator(null, clock);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        try {
            new EnergyReportCreator(fake, null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Test
    public void shouldAggregateThreeDaysAndHandlePartialThirdDay() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayAfterTomorrow = today.plusDays(2);
        List<OneInterval> intervals = new ArrayList<>();
        addConstantDay(intervals, today, 48, 50.0, 10.0, 40.0);
        addConstantDay(intervals, tomorrow, 48, 70.0, 15.0, 15.0);
        addConstantDay(intervals, dayAfterTomorrow, 12, 20.0, 5.0, 75.0);
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), UK_ZONE);
        EnergyReportCreator creator = new EnergyReportCreator(fake, clock);

        ThreeDayEnergyReport report = creator.createEnergyReport();

        assertEquals(3, report.days().size());
        assertEquals(tomorrow, report.cleanestday());
        assertTrue(report.partialdata());
        assertFalse(report.data());
        assertEquals(60.0, report.days().get(0).cleanenergypercentage());
        assertEquals(85.0, report.days().get(1).cleanenergypercentage());
        assertEquals(25.0, report.days().get(2).cleanenergypercentage());
        assertEquals(48, report.days().get(0).slotscount());
        assertTrue(report.days().get(0).complete());
        assertEquals(12, report.days().get(2).slotscount());
        assertFalse(report.days().get(2).complete());
        assertEquals(0.0, report.days().get(0).averageshares().get(FuelType.COAL));
        assertEquals(9, report.days().get(0).averageshares().size());
    }

    @Test
    public void shouldMarkCompleteFalseAndStillCalculateCleanestDayWhenThirdDayHasZeroSlots() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        LocalDate tomorrow = today.plusDays(1);
        List<OneInterval> intervals = new ArrayList<>();
        addConstantDay(intervals, today, 48, 70.0, 10.0, 20.0);
        addConstantDay(intervals, tomorrow, 48, 40.0, 10.0, 50.0);
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, true);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), UK_ZONE);
        EnergyReportCreator creator = new EnergyReportCreator(fake, clock);

        ThreeDayEnergyReport report = creator.createEnergyReport();

        assertEquals(today, report.cleanestday());
        assertTrue(report.partialdata());
        assertTrue(report.data());
        assertEquals(0, report.days().get(2).slotscount());
        assertEquals(0.0, report.days().get(2).cleanenergypercentage());
        assertFalse(report.days().get(2).complete());
    }

    @Test
    public void shouldReturnNullCleanestDayWhenNoSlotsExistForAllThreeDays() {
        FakeEnergyForecast fake = new FakeEnergyForecast(List.of(), false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), UK_ZONE);
        EnergyReportCreator creator = new EnergyReportCreator(fake, clock);

        ThreeDayEnergyReport report = creator.createEnergyReport();

        assertEquals(3, report.days().size());
        assertNull(report.cleanestday());
        assertTrue(report.partialdata());
    }

    @Test
    public void shouldSelectEarlierDayOnTieAndNotMarkPartialWhenAllDaysComplete() {
        LocalDate today = LocalDate.of(2026, 12, 1);
        List<OneInterval> intervals = new ArrayList<>();
        addConstantDay(intervals, today, 48, 60.0, 10.0, 30.0);
        addConstantDay(intervals, today.plusDays(1), 48, 60.0, 10.0, 30.0);
        addConstantDay(intervals, today.plusDays(2), 48, 40.0, 10.0, 50.0);
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T06:00:00Z"), UK_ZONE);
        EnergyReportCreator creator = new EnergyReportCreator(fake, clock);

        ThreeDayEnergyReport report = creator.createEnergyReport();

        assertEquals(today, report.cleanestday());
        assertFalse(report.partialdata());
    }

    @Test
    public void shouldGroupIntervalsByLondonDayAndIgnoreOutOfRangeSlots() {
        LocalDate summerDay = LocalDate.of(2026, 6, 1);
        List<OneInterval> intervals = new ArrayList<>();
        intervals.add(intervalAt(Instant.parse("2026-05-31T22:30:00Z"), 100.0, 0.0, 0.0));
        intervals.add(intervalAt(Instant.parse("2026-05-31T23:00:00Z"), 80.0, 0.0, 20.0));
        intervals.add(intervalAt(Instant.parse("2026-06-04T00:00:00Z"), 100.0, 0.0, 0.0));
        FakeEnergyForecast fake = new FakeEnergyForecast(intervals, false);
        Clock clock = Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), UK_ZONE);
        EnergyReportCreator creator = new EnergyReportCreator(fake, clock);

        ThreeDayEnergyReport report = creator.createEnergyReport();

        assertEquals(summerDay, report.cleanestday());
        assertEquals(1, report.days().get(0).slotscount());
        assertEquals(80.0, report.days().get(0).cleanenergypercentage());
        assertEquals(0, report.days().get(1).slotscount());
        assertEquals(0, report.days().get(2).slotscount());
    }
}
