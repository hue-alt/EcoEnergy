package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.BookingEntity;
import com.ecoenergy.ecoenergyapi.domain.booking.BookingRepository;
import com.ecoenergy.ecoenergyapi.domain.booking.ChargerEntity;
import com.ecoenergy.ecoenergyapi.domain.booking.ChargerRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ChargerControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChargerRepository chargerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @AfterEach
    public void cleanUpBookings() {
        bookingRepository.deleteAll();
    }

    @Test
    public void shouldReturnFourSeededChargersOrderedById() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/chargers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("LON-SOHO-01"))
                .andExpect(jsonPath("$[0].name").value("London Soho Ultra"))
                .andExpect(jsonPath("$[0].location").value("London, Soho Square 12"))
                .andExpect(jsonPath("$[0].powerKw").value(150))
                .andExpect(jsonPath("$[0].connectorType").value("CCS"))
                .andExpect(jsonPath("$[1].code").value("LON-CAM-02"))
                .andExpect(jsonPath("$[2].code").value("MAN-PIC-01"))
                .andExpect(jsonPath("$[3].code").value("EDI-WAV-01"));
    }

    @Test
    public void shouldEnforcePostgresExclusionConstraintOnlyForActiveOverlappingBookingsOnSameCharger() {
        List<ChargerEntity> chargers = chargerRepository.findAllByOrderByIdAsc();
        assertEquals(4, chargers.size());
        ChargerEntity charger1 = chargers.get(0);
        ChargerEntity charger2 = chargers.get(1);
        Instant now = Instant.parse("2026-12-01T10:00:00Z");

        Instant t12 = Instant.parse("2026-12-05T12:00:00Z");
        Instant t13 = Instant.parse("2026-12-05T13:00:00Z");
        Instant t14 = Instant.parse("2026-12-05T14:00:00Z");
        Instant t15 = Instant.parse("2026-12-05T15:00:00Z");
        Instant t16 = Instant.parse("2026-12-05T16:00:00Z");

        BookingEntity first = bookingRepository.saveAndFlush(BookingEntity.createActive(charger1, "Jan", t12, t14, 2, new BigDecimal("70.00"), now));
        assertNotNull(first.getId());

        BookingEntity adjacent = bookingRepository.saveAndFlush(BookingEntity.createActive(charger1, "Anna", t14, t16, 2, null, now));
        assertNotNull(adjacent.getId());

        BookingEntity otherCharger = bookingRepository.saveAndFlush(BookingEntity.createActive(charger2, "Ewa", t12, t14, 2, null, now));
        assertNotNull(otherCharger.getId());

        BookingEntity overlapping = BookingEntity.createActive(charger1, "Piotr", t13, t15, 2, null, now);
        try {
            bookingRepository.saveAndFlush(overlapping);
            fail("Expected DataIntegrityViolationException from PostgreSQL EXCLUDE constraint");
        } catch (DataIntegrityViolationException ignored) {
        }

        first.cancel();
        bookingRepository.saveAndFlush(first);

        BookingEntity rebooked = bookingRepository.saveAndFlush(BookingEntity.createActive(charger1, "Piotr", t12, t14, 2, null, now));
        assertNotNull(rebooked.getId());
    }
}
