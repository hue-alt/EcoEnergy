package com.ecoenergy.ecoenergyapi.domain.exception;

public abstract class EcoEnergyException extends RuntimeException {
    private final ErrorCodes errorcode;

    protected EcoEnergyException(ErrorCodes errorcode, String message) {
        super(message);
        this.errorcode = errorcode;
    }

    protected EcoEnergyException(ErrorCodes errorcode, String message, Throwable cause) {
        super(message, cause);
        this.errorcode = errorcode;
    }

    public ErrorCodes getErrorcode() {
        return errorcode;
    }
}
