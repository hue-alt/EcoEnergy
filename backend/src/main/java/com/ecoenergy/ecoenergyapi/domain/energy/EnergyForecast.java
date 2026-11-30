package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.Instant;

public interface EnergyForecast {
    ForecastData getForecast(Instant from, Instant to);
}
