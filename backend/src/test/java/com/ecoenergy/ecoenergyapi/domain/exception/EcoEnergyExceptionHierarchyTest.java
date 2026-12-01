package com.ecoenergy.ecoenergyapi.domain.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EcoEnergyExceptionHierarchyTest {

    @Test
    public void shouldPreserveErrorCodesMessagesAndCauseAcrossSubclasses() {
        DomainValidationException validation = new DomainValidationException(ErrorCodes.INVALID_CHARGING_HOURS, "Hours out of range");
        assertTrue(validation instanceof EcoEnergyException);
        assertTrue(validation instanceof RuntimeException);
        assertEquals(ErrorCodes.INVALID_CHARGING_HOURS, validation.getErrorcode());
        assertEquals("Hours out of range", validation.getMessage());

        ResourceNotFoundException notFound = new ResourceNotFoundException(ErrorCodes.CHARGER_NOT_FOUND, "Charger missing");
        assertEquals(ErrorCodes.CHARGER_NOT_FOUND, notFound.getErrorcode());
        assertEquals("Charger missing", notFound.getMessage());

        BookingConflictException conflict = new BookingConflictException("Slot occupied");
        assertEquals(ErrorCodes.BOOKING_CONFLICT, conflict.getErrorcode());
        assertEquals("Slot occupied", conflict.getMessage());

        IllegalStateException rootCause = new IllegalStateException("timeout");
        ExternalForecastUnavailableException unavailableNoCause = new ExternalForecastUnavailableException("API down");
        ExternalForecastUnavailableException unavailableWithCause = new ExternalForecastUnavailableException("API down", rootCause);
        assertEquals(ErrorCodes.FORECAST_UNAVAILABLE, unavailableNoCause.getErrorcode());
        assertNull(unavailableNoCause.getCause());
        assertEquals(ErrorCodes.FORECAST_UNAVAILABLE, unavailableWithCause.getErrorcode());
        assertSame(rootCause, unavailableWithCause.getCause());
    }
}
