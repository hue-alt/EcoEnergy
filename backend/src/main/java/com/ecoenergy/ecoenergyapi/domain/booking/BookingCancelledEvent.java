package com.ecoenergy.ecoenergyapi.domain.booking;

import java.time.Instant;

public record BookingCancelledEvent(
        Long bookingId,
        Long chargerId,
        String chargerCode,
        Instant cancelledAt
) {
}
