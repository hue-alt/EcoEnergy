package com.ecoenergy.ecoenergyapi.domain.exception;

public class BookingConflictException extends EcoEnergyException {
    public BookingConflictException(String message) {
        super(ErrorCodes.BOOKING_CONFLICT, message);
    }
}
