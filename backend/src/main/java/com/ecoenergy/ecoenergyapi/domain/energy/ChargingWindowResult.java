package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.Instant;

public record ChargingWindowResult(Instant start, Instant end, int timeframe,
                                   double cleanenergypercentage, boolean partialdata) {
    public ChargingWindowResult {
        if(start == null || end == null || !start.isBefore(end) || timeframe < 1 || timeframe > 6){
            throw new IllegalArgumentException();
        }
    }
}
