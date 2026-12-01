package com.ecoenergy.ecoenergyapi.api;


import com.ecoenergy.ecoenergyapi.domain.exception.BookingConflictException;
import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.EcoEnergyException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import com.ecoenergy.ecoenergyapi.domain.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final Clock clock;
    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    private HttpStatus getStatus(EcoEnergyException exception) {
        switch (exception) {
            case DomainValidationException e:
                return HttpStatus.BAD_REQUEST;
            case ResourceNotFoundException e:
                return HttpStatus.NOT_FOUND;
            case BookingConflictException e:
                return HttpStatus.CONFLICT;
            case ExternalForecastUnavailableException e:
                return HttpStatus.SERVICE_UNAVAILABLE;
            default:
                return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    private ResponseEntity<ErrorResponse> buildError(HttpStatus status, String code, String message) {
        ErrorResponse body = new ErrorResponse(status.value(), code, message, clock.instant());
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(EcoEnergyException.class)
    public ResponseEntity<ErrorResponse> error(EcoEnergyException exception) {
        HttpStatus status = getStatus(exception);
        String code = ErrorCodes.VALIDATION_ERROR.name();
        if (exception.getErrorcode() != null) {
            code = exception.getErrorcode().name();
        }
        return buildError(status, code, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR.name(), "Invalid value for parameter '" + ex.getName() + "'");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR.name(), "Missing required parameter '" + ex.getParameterName() + "'");
    }
}
