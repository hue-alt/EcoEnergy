package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.Instant;
import java.util.List;

public class FakeEnergyForecast implements EnergyForecast {

    private final List<OneInterval> intervals;
    private final boolean cache;
    private Instant lastFrom;
    private Instant lastTo;

    public FakeEnergyForecast(List<OneInterval> intervals, boolean cache) {
        this.intervals = List.copyOf(intervals);
        this.cache = cache;
    }

    @Override
    public ForecastData getForecast(Instant from, Instant to) {
        this.lastFrom = from;
        this.lastTo = to;
        return new ForecastData(intervals, cache);
    }

    public Instant getLastFrom() {
        return lastFrom;
    }

    public Instant getLastTo() {
        return lastTo;
    }
}
