package com.ecoenergy.ecoenergyapi.domain.energy;

import java.util.Map;

public record OneInterval(TimeInterval timeinterval, Map<FuelType, Double>fuelusepercentage) implements Comparable<OneInterval> {
    public OneInterval {
        if(timeinterval == null){
            throw new IllegalArgumentException("timeinterval is null");
        }else if(fuelusepercentage == null){
            throw new IllegalArgumentException("fuelusepercentage is null");
        }
        for (Map.Entry<FuelType, Double>data : fuelusepercentage.entrySet()) {
            if (data.getKey() == null || data.getValue() == null || !Double.isFinite(data.getValue()) || data.getValue() < 0.0) {
                throw new IllegalArgumentException("Percentages must be not-null and non-negative values");
            }
        }
        fuelusepercentage = Map.copyOf(fuelusepercentage);
    }

    @Override
    public int compareTo(OneInterval other) {
        return timeinterval.compareTo(other.timeinterval);
    }

    public double percentageFor(FuelType fuel) {
        if (fuel == null) {
            return 0.0;
        }
        if(!fuelusepercentage.containsKey(fuel)){
            return 0.0;
        }
        return fuelusepercentage.get(fuel);
    }

    public double cleanEnergyPercentage() {
        double sum = 0;
        for(Map.Entry<FuelType, Double>data : fuelusepercentage.entrySet()){
            if(data.getKey().cleanCheck()) {
                double currentvalue = data.getValue();
                sum += currentvalue;
            }
        }
        return sum;
    }
}
