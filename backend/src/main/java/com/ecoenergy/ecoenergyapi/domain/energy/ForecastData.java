package com.ecoenergy.ecoenergyapi.domain.energy;

import java.util.List;

public record ForecastData(List<OneInterval>intervals, boolean cache) {
    public ForecastData{
        if(intervals ==  null){
            throw new IllegalArgumentException();
        }
        intervals = List.copyOf(intervals);
    }
}
