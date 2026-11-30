package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.LocalDate;
import java.util.Map;

public record DailyEnergyReport(LocalDate currentdate, Map<FuelType, Double> averageshares,
                                double cleanenergypercentage, int slotscount, boolean complete) {
    public DailyEnergyReport {
        if (currentdate == null || slotscount < 0 || averageshares == null) {
            throw new IllegalArgumentException();
        }
        averageshares = Map.copyOf(averageshares);
    }
}
