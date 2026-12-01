package com.ecoenergy.ecoenergyapi.domain.booking;

import com.ecoenergy.ecoenergyapi.domain.exception.DomainValidationException;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class BookingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charger_id", nullable = false)
    private ChargerEntity charger;

    @Column(name = "driver_name", nullable = false, length = 100)
    private String driverName;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "duration_hours", nullable = false)
    private int durationHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "estimated_clean_perc", precision = 5, scale = 2)
    private BigDecimal estimatedCleanPerc;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BookingEntity() {
    }

    public static BookingEntity createActive(
            ChargerEntity charger,
            String driverName,
            Instant startTime,
            Instant endTime,
            int durationHours,
            BigDecimal estimatedCleanPerc,
            Instant createdAt
    ) {
        if (charger == null || createdAt == null) {
            throw new DomainValidationException(ErrorCodes.VALIDATION_ERROR, "charger and createdAt are required");
        }
        if (driverName == null || driverName.isBlank()) {
            throw new DomainValidationException(ErrorCodes.VALIDATION_ERROR, "driverName is required");
        }
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new DomainValidationException(ErrorCodes.INVALID_START_TIME, "startTime must be before endTime");
        }
        if (durationHours < 1 || durationHours > 6) {
            throw new DomainValidationException(ErrorCodes.INVALID_CHARGING_HOURS, "durationHours must be between 1 and 6");
        }
        BookingEntity booking = new BookingEntity();
        booking.charger = charger;
        booking.driverName = driverName.trim();
        booking.startTime = startTime;
        booking.endTime = endTime;
        booking.durationHours = durationHours;
        booking.status = BookingStatus.ACTIVE;
        booking.estimatedCleanPerc = estimatedCleanPerc;
        booking.createdAt = createdAt;
        return booking;
    }

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
    }

    public Long getId() {
        return id;
    }

    public ChargerEntity getCharger() {
        return charger;
    }

    public String getDriverName() {
        return driverName;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public int getDurationHours() {
        return durationHours;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public BigDecimal getEstimatedCleanPerc() {
        return estimatedCleanPerc;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
