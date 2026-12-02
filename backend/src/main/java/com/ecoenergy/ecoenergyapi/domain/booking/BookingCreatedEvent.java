package com.ecoenergy.ecoenergyapi.domain.booking;

import java.time.Instant;

public record BookingCreatedEvent(
        Long bookingId,
        Long chargerId,
        String chargerCode,
        String driverName,
        Instant startTime,
        Instant endTime,
        Instant occurredAt
) {
}
