package com.ecoenergy.ecoenergyapi.domain.booking;

import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

public class BookingEntityTest {

    @Test
    public void shouldCreateActiveBookingAndTransitionToCancelled() {
        ChargerEntity charger = new ChargerEntity();
        Instant start = Instant.parse("2026-12-05T12:00:00Z");
        Instant end = Instant.parse("2026-12-05T14:00:00Z");
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        BigDecimal cleanPerc = new BigDecimal("74.50");

        BookingEntity booking = BookingEntity.createActive(charger, "  Jan Kowalski  ", start, end, 2, cleanPerc, now);

        assertSame(charger, booking.getCharger());
        assertEquals("Jan Kowalski", booking.getDriverName());
        assertEquals(start, booking.getStartTime());
        assertEquals(end, booking.getEndTime());
        assertEquals(2, booking.getDurationHours());
        assertEquals(BookingStatus.ACTIVE, booking.getStatus());
        assertEquals(cleanPerc, booking.getEstimatedCleanPerc());
        assertEquals(now, booking.getCreatedAt());

        booking.cancel();
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
    }

    @Test
    public void shouldRejectInvalidBookingArgumentsWithDomainValidationException() {
        ChargerEntity charger = new ChargerEntity();
        Instant start = Instant.parse("2026-12-05T12:00:00Z");
        Instant end = Instant.parse("2026-12-05T14:00:00Z");
        Instant now = Instant.parse("2026-12-01T10:00:00Z");

        try {
            BookingEntity.createActive(null, "Jan", start, end, 2, null, now);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.VALIDATION_ERROR, ex.getErrorcode());
        }

        try {
            BookingEntity.createActive(charger, "   ", start, end, 2, null, now);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.VALIDATION_ERROR, ex.getErrorcode());
        }

        try {
            BookingEntity.createActive(charger, "Jan", start, start, 2, null, now);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.INVALID_START_TIME, ex.getErrorcode());
        }

        try {
            BookingEntity.createActive(charger, "Jan", start, end, 0, null, now);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.INVALID_CHARGING_HOURS, ex.getErrorcode());
        }

        try {
            BookingEntity.createActive(charger, "Jan", start, end, 7, null, now);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.INVALID_CHARGING_HOURS, ex.getErrorcode());
        }

        try {
            BookingEntity.createActive(charger, "Jan", start, end, 2, null, null);
            fail("Expected DomainValidationException");
        } catch (DomainValidationException ex) {
            assertEquals(ErrorCodes.VALIDATION_ERROR, ex.getErrorcode());
        }
    }
}
