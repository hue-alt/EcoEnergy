package com.ecoenergy.ecoenergyapi.domain.energy;

import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;

public class ChargingWindowFinder {
    private static final ZoneId zoneId = ZoneId.of("Europe/London");
    private static final int MINIMUMHOURS = 1;
    private static final int MAXIMUMHOURS = 6;
    private static final int SLOTSPERHOUR = 2;

    private final EnergyForecast energyforecast;
    private final Clock clock;

    public ChargingWindowFinder(EnergyForecast energyforecast, Clock clock){
        if(energyforecast == null || clock == null){
            throw new IllegalArgumentException();
        }
        this.energyforecast = energyforecast;
        this.clock = clock;
    }

    public ChargingWindowResult findBestWindow(int duration){
        if(duration < MINIMUMHOURS || duration > MAXIMUMHOURS){
            throw new DomainValidationException(ErrorCodes.INVALID_CHARGING_HOURS, "Charging hours must be between 1 and 6");
        }
        int requiredslots = SLOTSPERHOUR *  duration;
        Instant start = clock.instant();
        LocalDate today = LocalDate.now(clock.withZone(zoneId));
        Instant end = today.plusDays(2).atStartOfDay(zoneId).toInstant();
        ForecastData datapackage = energyforecast.getForecast(start, end);
        ArrayList<OneInterval> candidates =  new ArrayList<>();
        for(int i = 0; i < datapackage.intervals().size(); i++){
            OneInterval current = datapackage.intervals().get(i);
            Instant intervalStart = current.timeinterval().left();
            if(!intervalStart.isBefore(start) && intervalStart.isBefore(end)){
                candidates.add(current);
            }
        }
        candidates.sort(Comparator.comparing(OneInterval::timeinterval));

        Instant beststart = null;
        Instant bestend = null;
        double bestaverage = -1.0;

        for (int i = 0; i <= candidates.size() - requiredslots; i++) {
            boolean continuous = true;
            for (int j = i + 1; j < i + requiredslots; j++) {
                TimeInterval previous = candidates.get(j - 1).timeinterval();
                TimeInterval next = candidates.get(j).timeinterval();
                if (!previous.isAdjacentTo(next)) {
                    continuous = false;
                    break;
                }
            }
            if (!continuous) {
                continue;
            }
            double cleansum = 0.0;
            for (int j = i; j < i + requiredslots; j++) {
                cleansum += candidates.get(j).cleanEnergyPercentage();
            }
            double average = cleansum / requiredslots;
            if (average > bestaverage) {
                bestaverage = average;
                beststart = candidates.get(i).timeinterval().left();
                bestend = candidates.get(i + requiredslots - 1).timeinterval().right();
            }
        }
        if(beststart == null || bestend == null){
            throw new ExternalForecastUnavailableException("No continuous charging window available for " + duration + " hours");
        }
        bestaverage = Math.round(bestaverage * 100.0) / 100.0;
        long expectedSlots = Duration.between(start, end).toMinutes() / 30;
        boolean partialData = datapackage.cache() || candidates.size() < expectedSlots;
        return new ChargingWindowResult(beststart, bestend, duration, bestaverage, partialData);
    }
}
