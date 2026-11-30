package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ThreeDayEnergyReport(List<DailyEnergyReport> days,
                                   LocalDate cleanestday, boolean partialdata, boolean data) {
    public ThreeDayEnergyReport{
        if(days == null){
            throw new IllegalArgumentException();
        }
        for(int i = 0; i < days.size(); i++){
            if(days.get(i) == null){
                throw new IllegalArgumentException();
            }
        }
        days = List.copyOf(days);
    }
}
