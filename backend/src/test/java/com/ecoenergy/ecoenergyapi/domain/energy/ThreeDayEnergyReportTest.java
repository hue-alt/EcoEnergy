package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ThreeDayEnergyReportTest {

    private static DailyEnergyReport sampleDay(LocalDate date) {
        return new DailyEnergyReport(date, Map.of(FuelType.WIND, 50.0), 50.0, 48, true);
    }

    @Test
    public void shouldCreateValidReportAndAllowNullCleanestDay() {
        DailyEnergyReport emptyDay = new DailyEnergyReport(LocalDate.of(2026, 12, 1), Map.of(), 0.0, 0, false);
        ThreeDayEnergyReport report = new ThreeDayEnergyReport(List.of(emptyDay), null, true, true);

        assertEquals(1, report.days().size());
        assertNull(report.cleanestday());
        assertTrue(report.partialdata());
        assertTrue(report.data());
    }

    @Test
    public void shouldRejectNullDaysListOrNullElement() {
        try {
            new ThreeDayEnergyReport(null, null, false, false);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        List<DailyEnergyReport> withNull = Arrays.asList(sampleDay(LocalDate.of(2026, 12, 1)), null);
        try {
            new ThreeDayEnergyReport(withNull, LocalDate.of(2026, 12, 1), false, false);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Test
    public void shouldDefensivelyCopyAndKeepDaysUnmodifiable() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        List<DailyEnergyReport> mutable = new ArrayList<>();
        mutable.add(sampleDay(date));
        ThreeDayEnergyReport report = new ThreeDayEnergyReport(mutable, date, false, false);

        mutable.clear();

        assertEquals(1, report.days().size());
        try {
            report.days().add(sampleDay(date.plusDays(1)));
            fail("Expected UnsupportedOperationException");
        } catch (UnsupportedOperationException ignored) {
        }
    }
}
