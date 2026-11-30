package com.ecoenergy.ecoenergyapi.domain.exception;

public class DomainValidationException extends EcoEnergyException {
    public DomainValidationException(ErrorCodes errorcode, String message) {
        super(errorcode, message);
    }
}
