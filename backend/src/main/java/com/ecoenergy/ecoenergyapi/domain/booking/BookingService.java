package com.ecoenergy.ecoenergyapi.domain.booking;

import com.ecoenergy.ecoenergyapi.domain.energy.EnergyForecast;
import com.ecoenergy.ecoenergyapi.domain.energy.ForecastData;
import com.ecoenergy.ecoenergyapi.domain.energy.OneInterval;
import com.ecoenergy.ecoenergyapi.domain.exception.BookingConflictException;
import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import com.ecoenergy.ecoenergyapi.domain.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private final ChargerRepository chargerRepository;
    private final BookingRepository bookingRepository;
    private final EnergyForecast energyForecast;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    public BookingService(
            ChargerRepository chargerRepository,
            BookingRepository bookingRepository,
            EnergyForecast energyForecast,
            Clock clock,
            ApplicationEventPublisher eventPublisher
    ) {
        this.chargerRepository = chargerRepository;
        this.bookingRepository = bookingRepository;
        this.energyForecast = energyForecast;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public BookingEntity createBooking(Long chargerId, String driverName, Instant startTime, int durationHours) {
        Instant now = clock.instant();
        validateStartTime(startTime, now);
        if (durationHours < 1 || durationHours > 6) {
            throw new DomainValidationException(ErrorCodes.INVALID_CHARGING_HOURS, "Booking duration must be between 1 and 6 hours");
        }
        Optional<ChargerEntity> chargerOpt = chargerRepository.findByIdForUpdate(chargerId);
        if (chargerOpt.isEmpty()) {
            throw new ResourceNotFoundException(ErrorCodes.CHARGER_NOT_FOUND, "Charger not found: " + chargerId);
        }
        ChargerEntity charger = chargerOpt.get();
        Instant endTime = startTime.plus(durationHours, ChronoUnit.HOURS);
        if (bookingRepository.existsActiveOverlap(chargerId, startTime, endTime)) {
            throw new BookingConflictException("Charger is already booked for the selected time window");
        }

        BigDecimal estimatedCleanPerc = estimateCleanPercentage(startTime, endTime);
        BookingEntity booking = BookingEntity.createActive(charger, driverName, startTime, endTime, durationHours, estimatedCleanPerc, now);
        BookingEntity saved;
        try {
            saved = bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException | ConcurrencyFailureException ex) {
            throw new BookingConflictException("Charger is already booked for the selected time window");
        }

        eventPublisher.publishEvent(new BookingCreatedEvent(
                saved.getId(),
                charger.getId(),
                charger.getCode(),
                saved.getDriverName(),
                saved.getStartTime(),
                saved.getEndTime(),
                now
        ));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<BookingEntity> listBookings(Long chargerId, Instant from, Instant to, boolean includeCancelled) {
        List<BookingEntity> all = bookingRepository.findAllWithChargerOrderByStartTimeAsc();
        List<BookingEntity> filtered = new ArrayList<>();
        for (BookingEntity booking : all) {
            if (!includeCancelled && booking.getStatus() != BookingStatus.ACTIVE) {
                continue;
            }
            if (chargerId != null && !booking.getCharger().getId().equals(chargerId)) {
                continue;
            }
            if (from != null && !booking.getEndTime().isAfter(from)) {
                continue;
            }
            if (to != null && !booking.getStartTime().isBefore(to)) {
                continue;
            }
            filtered.add(booking);
        }
        return filtered;
    }

    @Transactional
    public void cancelBooking(Long bookingId) {
        Optional<BookingEntity> bookingOpt = bookingRepository.findByIdWithCharger(bookingId);
        if (bookingOpt.isEmpty()) {
            throw new ResourceNotFoundException(ErrorCodes.BOOKING_NOT_FOUND, "Booking not found: " + bookingId);
        }
        BookingEntity booking = bookingOpt.get();
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return;
        }
        booking.cancel();
        bookingRepository.saveAndFlush(booking);

        eventPublisher.publishEvent(new BookingCancelledEvent(
                booking.getId(),
                booking.getCharger().getId(),
                booking.getCharger().getCode(),
                clock.instant()
        ));
    }

    private void validateStartTime(Instant startTime, Instant now) {
        if (startTime == null) {
            throw new DomainValidationException(ErrorCodes.INVALID_START_TIME, "Booking startTime is required");
        }
        if (startTime.isBefore(now)) {
            throw new DomainValidationException(ErrorCodes.BOOKING_IN_PAST, "Booking start time cannot be in the past");
        }
        ZonedDateTime utcStart = startTime.atZone(ZoneOffset.UTC);
        int minute = utcStart.getMinute();
        if (utcStart.getSecond() != 0 || utcStart.getNano() != 0 || (minute != 0 && minute != 30)) {
            throw new DomainValidationException(ErrorCodes.INVALID_START_TIME, "Booking start time must align with 30-minute intervals (:00 or :30)");
        }
    }

    private BigDecimal estimateCleanPercentage(Instant startTime, Instant endTime) {
        try {
            ForecastData forecast = energyForecast.getForecast(startTime, endTime);
            long expectedSlots = Duration.between(startTime, endTime).toMinutes() / 30;
            double sum = 0.0;
            int count = 0;
            for (OneInterval interval : forecast.intervals()) {
                Instant slotStart = interval.timeinterval().left();
                Instant slotEnd = interval.timeinterval().right();
                if (!slotStart.isBefore(startTime) && !slotEnd.isAfter(endTime)) {
                    sum += interval.cleanEnergyPercentage();
                    count++;
                }
            }
            if (count == 0 || count < expectedSlots) {
                return null;
            }
            return BigDecimal.valueOf(sum / count).setScale(2, RoundingMode.HALF_UP);
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
