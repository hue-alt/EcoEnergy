package com.ecoenergy.ecoenergyapi.domain.exception;

public class ResourceNotFoundException extends EcoEnergyException {
    public ResourceNotFoundException(ErrorCodes errorcode, String message) {
        super(errorcode, message);
    }
}
