package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.BookingEntity;
import com.ecoenergy.ecoenergyapi.domain.booking.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingData(
        Long id,
        Long chargerId,
        String chargerCode,
        String chargerName,
        String driverName,
        Instant startTime,
        Instant endTime,
        int durationHours,
        BookingStatus status,
        BigDecimal estimatedCleanPerc,
        Instant createdAt
) {
    public static BookingData from(BookingEntity entity) {
        return new BookingData(
                entity.getId(),
                entity.getCharger().getId(),
                entity.getCharger().getCode(),
                entity.getCharger().getName(),
                entity.getDriverName(),
                entity.getStartTime(),
                entity.getEndTime(),
                entity.getDurationHours(),
                entity.getStatus(),
                entity.getEstimatedCleanPerc(),
                entity.getCreatedAt()
        );
    }
}
