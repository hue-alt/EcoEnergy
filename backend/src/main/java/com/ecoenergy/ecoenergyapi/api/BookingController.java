package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.BookingEntity;
import com.ecoenergy.ecoenergyapi.domain.booking.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings")
    public List<BookingData> listBookings(
            @RequestParam(required = false) Long chargerId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "false") boolean includeCancelled
    ) {
        List<BookingEntity> entities = bookingService.listBookings(chargerId, from, to, includeCancelled);
        List<BookingData> result = new ArrayList<>();
        for (BookingEntity entity : entities) {
            result.add(BookingData.from(entity));
        }
        return result;
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingData> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        BookingEntity created = bookingService.createBooking(request.chargerId(), request.driverName(), request.startTime(), request.durationHours());
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingData.from(created));
    }

    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long id) {
        bookingService.cancelBooking(id);
        return ResponseEntity.noContent().build();
    }
}
