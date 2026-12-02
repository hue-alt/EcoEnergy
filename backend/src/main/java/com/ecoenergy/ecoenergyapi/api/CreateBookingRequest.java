package com.ecoenergy.ecoenergyapi.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateBookingRequest(
        @NotNull(message = "chargerId is required") Long chargerId,
        @NotBlank(message = "driverName must not be blank") @Size(max = 100, message = "driverName must be at most 100 characters") String driverName,
        @NotNull(message = "startTime is required") Instant startTime,
        @NotNull(message = "durationHours is required") @Min(value = 1, message = "durationHours must be between 1 and 6") @Max(value = 6, message = "durationHours must be between 1 and 6") Integer durationHours
) {
}
