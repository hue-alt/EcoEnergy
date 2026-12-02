package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.BookingCancelledEvent;
import com.ecoenergy.ecoenergyapi.domain.booking.BookingCreatedEvent;
import com.ecoenergy.ecoenergyapi.domain.booking.BookingRepository;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@RecordApplicationEvents
public class BookingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("ecoenergy.carbon-api.base-url", new Supplier<Object>() {
            @Override
            public Object get() {
                return wireMock.baseUrl();
            }
        });
    }

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock bookingTestClock() {
            return Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ApplicationEvents applicationEvents;

    @AfterEach
    public void cleanUp() {
        bookingRepository.deleteAll();
    }

    private static String stubForecastPayloadForWindow() {
        return """
                {
                  "data": [
                    {"from": "2026-12-02T12:00Z", "to": "2026-12-02T12:30Z", "generationmix": [{"fuel": "wind", "perc": 80.0}, {"fuel": "gas", "perc": 20.0}]},
                    {"from": "2026-12-02T12:30Z", "to": "2026-12-02T13:00Z", "generationmix": [{"fuel": "wind", "perc": 60.0}, {"fuel": "gas", "perc": 40.0}]}
                  ]
                }
                """;
    }

    private static long extractId(String json) {
        Matcher matcher = Pattern.compile("\"id\":(\\d+)").matcher(json);
        assertTrue(matcher.find(), "Expected numeric id in JSON: " + json);
        return Long.parseLong(matcher.group(1));
    }

    @Test
    public void shouldCreateListCancelRebookAndPublishObserverEvents() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(stubForecastPayloadForWindow())));

        String createBody = """
                {
                  "chargerId": 1,
                  "driverName": "Anna Nowak",
                  "startTime": "2026-12-02T12:00:00Z",
                  "durationHours": 1
                }
                """;

        MvcResult createdResult = mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargerId").value(1))
                .andExpect(jsonPath("$.chargerCode").value("LON-SOHO-01"))
                .andExpect(jsonPath("$.driverName").value("Anna Nowak"))
                .andExpect(jsonPath("$.startTime").value("2026-12-02T12:00:00Z"))
                .andExpect(jsonPath("$.endTime").value("2026-12-02T13:00:00Z"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.estimatedCleanPerc").value(70.0))
                .andReturn();

        long firstBookingId = extractId(createdResult.getResponse().getContentAsString());

        String overlappingBody = """
                {
                  "chargerId": 1,
                  "driverName": "Piotr",
                  "startTime": "2026-12-02T12:30:00Z",
                  "durationHours": 2
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlappingBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("BOOKING_CONFLICT"));

        String otherChargerSameTimeBody = """
                {
                  "chargerId": 2,
                  "driverName": "Ewa",
                  "startTime": "2026-12-02T12:00:00Z",
                  "durationHours": 2
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(otherChargerSameTimeBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargerId").value(2));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/bookings").param("chargerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(firstBookingId));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/bookings/" + firstBookingId))
                .andExpect(status().isNoContent());

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/bookings/" + firstBookingId))
                .andExpect(status().isNoContent());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/bookings").param("chargerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/bookings").param("chargerId", "1").param("includeCancelled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated());

        assertEquals(3, applicationEvents.stream(BookingCreatedEvent.class).count());
        assertEquals(1, applicationEvents.stream(BookingCancelledEvent.class).count());
    }

    @Test
    public void shouldAllowBookingOutsideForecastRangeWithNullEstimatedCleanPerc() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(500)));

        String farFutureBody = """
                {
                  "chargerId": 3,
                  "driverName": "Marek",
                  "startTime": "2026-12-10T14:30:00Z",
                  "durationHours": 3
                }
                """;

        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(farFutureBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargerId").value(3))
                .andExpect(jsonPath("$.endTime").value("2026-12-10T17:30:00Z"))
                .andExpect(jsonPath("$.estimatedCleanPerc").doesNotExist());
    }

    @Test
    public void shouldReturnAppropriate400And404ErrorsForInvalidBookings() throws Exception {
        String inPastBody = """
                {
                  "chargerId": 1,
                  "driverName": "Jan",
                  "startTime": "2026-12-01T09:00:00Z",
                  "durationHours": 2
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(inPastBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOKING_IN_PAST"));

        String badMinuteBody = """
                {
                  "chargerId": 1,
                  "driverName": "Jan",
                  "startTime": "2026-12-02T12:15:00Z",
                  "durationHours": 2
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(badMinuteBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_START_TIME"));

        String sevenHoursBody = """
                {
                  "chargerId": 1,
                  "driverName": "Jan",
                  "startTime": "2026-12-02T12:00:00Z",
                  "durationHours": 7
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(sevenHoursBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        String unknownChargerBody = """
                {
                  "chargerId": 999,
                  "driverName": "Jan",
                  "startTime": "2026-12-02T12:00:00Z",
                  "durationHours": 2
                }
                """;
        mockMvc.perform(MockMvcRequestBuilders.post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(unknownChargerBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHARGER_NOT_FOUND"));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/bookings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    }

    @Test
    public void shouldAllowOnlyOneWinnerAndReturnNineConflictsWhenTenThreadsBookSimultaneously() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(500)));

        int threads = 10;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch startGun = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        String payload = """
                {
                  "chargerId": 1,
                  "driverName": "Race Driver",
                  "startTime": "2026-12-02T12:00:00Z",
                  "durationHours": 3
                }
                """;

        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(new BookingRaceTask(port, payload, ready, startGun)));
        }

        ready.await();
        startGun.countDown();

        int createdCount = 0;
        int conflictCount = 0;
        for (Future<Integer> future : futures) {
            int httpStatus = future.get();
            if (httpStatus == 201) {
                createdCount++;
            } else if (httpStatus == 409) {
                conflictCount++;
            } else {
                fail("Unexpected HTTP status during concurrent booking: " + httpStatus);
            }
        }
        executor.shutdown();

        assertEquals(1, createdCount);
        assertEquals(9, conflictCount);
        assertEquals(1, bookingRepository.count());
    }

    private static class BookingRaceTask implements Callable<Integer> {
        private final int port;
        private final String payload;
        private final CountDownLatch ready;
        private final CountDownLatch startGun;

        private BookingRaceTask(int port, String payload, CountDownLatch ready, CountDownLatch startGun) {
            this.port = port;
            this.payload = payload;
            this.ready = ready;
            this.startGun = startGun;
        }

        @Override
        public Integer call() throws Exception {
            RestClient client = RestClient.create("http://localhost:" + port);
            ready.countDown();
            startGun.await();
            try {
                return client.post()
                        .uri("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity()
                        .getStatusCode()
                        .value();
            } catch (HttpClientErrorException ex) {
                return ex.getStatusCode().value();
            }
        }
    }
}
