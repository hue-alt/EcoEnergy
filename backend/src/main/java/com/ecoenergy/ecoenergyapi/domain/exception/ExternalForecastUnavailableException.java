package com.ecoenergy.ecoenergyapi.domain.exception;

public class ExternalForecastUnavailableException extends EcoEnergyException {
    public ExternalForecastUnavailableException(String message) {
        super(ErrorCodes.FORECAST_UNAVAILABLE, message);
    }

    public ExternalForecastUnavailableException(String message, Throwable cause) {
        super(ErrorCodes.FORECAST_UNAVAILABLE, message, cause);
    }
}
