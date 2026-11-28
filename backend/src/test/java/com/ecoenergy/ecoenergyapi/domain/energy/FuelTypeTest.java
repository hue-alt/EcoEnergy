package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class FuelTypeTest {

    @Test
    public void shouldMarkCleanAndNonCleanFuelTypesCorrectly() {
        List<FuelType> cleanFuels = List.of(FuelType.BIOMASS, FuelType.NUCLEAR, FuelType.HYDRO, FuelType.WIND, FuelType.SOLAR);
        List<FuelType> nonCleanFuels = List.of(FuelType.GAS, FuelType.COAL, FuelType.IMPORTS, FuelType.OTHER);
        for (FuelType fuel : cleanFuels) {
            assertTrue(fuel.cleanCheck());
        }
        for (FuelType fuel : nonCleanFuels) {
            assertFalse(fuel.cleanCheck());
        }
    }

    @Test
    public void shouldExposeLowercaseApiTypenames() {
        assertEquals("biomass", FuelType.BIOMASS.typename());
        assertEquals("nuclear", FuelType.NUCLEAR.typename());
        assertEquals("hydro", FuelType.HYDRO.typename());
        assertEquals("wind", FuelType.WIND.typename());
        assertEquals("solar", FuelType.SOLAR.typename());
        assertEquals("gas", FuelType.GAS.typename());
        assertEquals("coal", FuelType.COAL.typename());
        assertEquals("imports", FuelType.IMPORTS.typename());
        assertEquals("other", FuelType.OTHER.typename());
    }

    @Test
    public void shouldResolveApiNameIgnoringCaseAndWhitespace() {
        assertEquals(Optional.of(FuelType.BIOMASS), FuelType.nameCheck("biomass"));
        assertEquals(Optional.of(FuelType.NUCLEAR), FuelType.nameCheck("NUCLEAR"));
        assertEquals(Optional.of(FuelType.HYDRO), FuelType.nameCheck("  Hydro  "));
        assertEquals(Optional.of(FuelType.WIND), FuelType.nameCheck("WiNd"));
        assertEquals(Optional.of(FuelType.SOLAR), FuelType.nameCheck(" solar"));
        assertEquals(Optional.of(FuelType.GAS), FuelType.nameCheck("gas"));
        assertEquals(Optional.of(FuelType.COAL), FuelType.nameCheck("COAL"));
        assertEquals(Optional.of(FuelType.IMPORTS), FuelType.nameCheck("imports "));
        assertEquals(Optional.of(FuelType.OTHER), FuelType.nameCheck("Other"));
    }

    @Test
    public void shouldReturnEmptyOptionalForBlankNullOrUnknownNames() {
        String[] invalidNames = {null, "", "   ", "\t\n", "diesel", "geothermal", "so lar", "solar1"};
        for (String rawName : invalidNames) {
            assertTrue(FuelType.nameCheck(rawName).isEmpty());
        }
    }

    @Test
    public void shouldContainExactlyNineFuelTypes() {
        assertEquals(9, FuelType.values().length);
    }
}
