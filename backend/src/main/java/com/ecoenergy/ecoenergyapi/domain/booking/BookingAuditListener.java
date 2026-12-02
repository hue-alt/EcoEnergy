package com.ecoenergy.ecoenergyapi.domain.booking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class BookingAuditListener {

    private static final Logger log = LoggerFactory.getLogger(BookingAuditListener.class);

    @EventListener
    public void onBookingCreated(BookingCreatedEvent event) {
        log.info("Booking created: id={}, charger={} ({}), driver={}, window={}..{}",
                event.bookingId(), event.chargerCode(), event.chargerId(), event.driverName(), event.startTime(), event.endTime());
    }

    @EventListener
    public void onBookingCancelled(BookingCancelledEvent event) {
        log.info("Booking cancelled: id={}, charger={} ({}), cancelledAt={}",
                event.bookingId(), event.chargerCode(), event.chargerId(), event.cancelledAt());
    }
}
