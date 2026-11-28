package com.ecoenergy.ecoenergyapi.domain.energy;

import org.springframework.expression.spel.ast.NullLiteral;

import java.util.Optional;

public enum FuelType {
    BIOMASS("biomass", true),
    NUCLEAR("nuclear", true),
    HYDRO("hydro", true),
    WIND("wind", true),
    SOLAR("solar", true),
    GAS("gas", false),
    COAL("coal", false),
    IMPORTS("imports", false),
    OTHER("other", false);
    private final boolean cleancheck;
    private final String typename;

    private FuelType(String typename, boolean cleancheck) {
        this.cleancheck = cleancheck;
        this.typename = typename;
    }

    public boolean cleanCheck() {
        return this.cleancheck;
    }

    public String typename() {
        return this.typename;
    }

    public static Optional<FuelType> nameCheck(String typename){
        if(typename == null || typename.isBlank()){
            return Optional.empty();
        }
        String actualizedname = typename.trim();
        for(FuelType fuelType : FuelType.values()){
            if(fuelType.typename().equalsIgnoreCase(actualizedname)){
                return Optional.of(fuelType);
            }
        }
        return Optional.empty();
    }
}
