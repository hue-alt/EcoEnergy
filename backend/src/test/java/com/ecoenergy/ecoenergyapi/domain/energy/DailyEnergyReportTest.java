package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class DailyEnergyReportTest {

    private static void expectInvalidReport(LocalDate date, Map<FuelType, Double> shares, int slotsCount) {
        try {
            new DailyEnergyReport(date, shares, 50.0, slotsCount, false);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Test
    public void shouldCreateValidReportIncludingZeroSlots() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        DailyEnergyReport report = new DailyEnergyReport(date, Map.of(FuelType.SOLAR, 25.0), 25.0, 0, false);

        assertEquals(date, report.currentdate());
        assertEquals(25.0, report.cleanenergypercentage());
        assertEquals(0, report.slotscount());
        assertFalse(report.complete());
    }

    @Test
    public void shouldRejectNullDateNullMapOrNegativeSlotsCount() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        Map<FuelType, Double> shares = Map.of(FuelType.WIND, 60.0);

        expectInvalidReport(null, shares, 10);
        expectInvalidReport(date, null, 10);
        expectInvalidReport(date, shares, -1);
    }

    @Test
    public void shouldDefensivelyCopyAndKeepSharesUnmodifiable() {
        Map<FuelType, Double> mutable = new HashMap<>();
        mutable.put(FuelType.WIND, 40.0);
        DailyEnergyReport report = new DailyEnergyReport(LocalDate.of(2026, 12, 1), mutable, 40.0, 48, true);

        mutable.put(FuelType.WIND, 90.0);

        assertEquals(40.0, report.averageshares().get(FuelType.WIND));
        try {
            report.averageshares().put(FuelType.SOLAR, 10.0);
            fail("Expected UnsupportedOperationException");
        } catch (UnsupportedOperationException ignored) {
        }
    }
}
