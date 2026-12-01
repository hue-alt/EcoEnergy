package com.ecoenergy.ecoenergyapi.api;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class EnergyControllerWireMockIntegrationTest {

    private static final DateTimeFormatter UK_API_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC);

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
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    private static String buildUkApiPayload() {
        StringBuilder sb = new StringBuilder("{\"data\":[");
        Instant start = Instant.parse("2026-12-01T00:00:00Z");
        Instant end = Instant.parse("2026-12-03T12:00:00Z");
        int idx = 0;
        for (Instant cursor = start; cursor.isBefore(end); cursor = cursor.plusSeconds(1800)) {
            if (idx > 0) {
                sb.append(',');
            }
            Instant next = cursor.plusSeconds(1800);
            boolean bestWindow = !cursor.isBefore(Instant.parse("2026-12-01T23:00:00Z")) && cursor.isBefore(Instant.parse("2026-12-02T01:00:00Z"));
            boolean dayTwo = !cursor.isBefore(Instant.parse("2026-12-02T00:00:00Z")) && cursor.isBefore(Instant.parse("2026-12-03T00:00:00Z"));
            double wind = bestWindow ? 85.0 : (dayTwo ? 60.0 : 30.0);
            double solar = 10.0;
            double gas = 100.0 - wind - solar;
            sb.append("{\"from\":\"").append(UK_API_FORMAT.format(cursor)).append("\",\"to\":\"").append(UK_API_FORMAT.format(next)).append("\",\"generationmix\":[");
            sb.append("{\"fuel\":\"wind\",\"perc\":").append(wind).append("},");
            sb.append("{\"fuel\":\"solar\",\"perc\":").append(solar).append("},");
            sb.append("{\"fuel\":\"gas\",\"perc\":").append(gas).append("}]}");
            idx++;
        }
        sb.append("]}");
        return sb.toString();
    }

    @Test
    public void shouldReturnEnergyMixAndChargingWindowAndUseFreshCache() throws Exception {
        String urlRegex = "/generation/\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}Z/\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}Z";
        wireMock.stubFor(get(urlPathMatching(urlRegex)).willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(buildUkApiPayload())));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/energy-mix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(3))
                .andExpect(jsonPath("$.cleanestday").value("2026-12-02"))
                .andExpect(jsonPath("$.partialdata").value(true))
                .andExpect(jsonPath("$.data").value(false));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/energy-mix")).andExpect(status().isOk());
        wireMock.verify(1, getRequestedFor(urlPathMatching(urlRegex)));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.start").value("2026-12-01T23:00:00Z"))
                .andExpect(jsonPath("$.end").value("2026-12-02T01:00:00Z"))
                .andExpect(jsonPath("$.timeframe").value(2))
                .andExpect(jsonPath("$.cleanenergypercentage").value(95.0))
                .andExpect(jsonPath("$.partialdata").value(false));
    }

    @Test
    public void shouldFallbackToBackupDataWhenApiReturns500AfterPriorSuccess() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(buildUkApiPayload())));
        mockMvc.perform(MockMvcRequestBuilders.get("/api/energy-mix")).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));

        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(500)));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.start").value("2026-12-01T23:00:00Z"))
                .andExpect(jsonPath("$.end").value("2026-12-02T01:00:00Z"))
                .andExpect(jsonPath("$.timeframe").value(2))
                .andExpect(jsonPath("$.partialdata").value(true));
    }

    @Test
    public void shouldReturn503WhenApiFailsOrReturnsEmptyPayloadOnColdStart() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(500)));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/energy-mix"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("FORECAST_UNAVAILABLE"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T10:00:00Z"));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "2"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("FORECAST_UNAVAILABLE"));
    }

    @Test
    public void shouldReturn503WhenUpstreamReturnsNullDataPayload() throws Exception {
        wireMock.stubFor(get(urlPathMatching("/generation/.*")).willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("{\"data\":null}")));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/energy-mix"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("FORECAST_UNAVAILABLE"));
    }

    @Test
    public void shouldReturn400WhenHoursParameterIsInvalidOrMissing() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_CHARGING_HOURS"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T10:00:00Z"));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_CHARGING_HOURS"));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window").param("hours", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/charging-window"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
