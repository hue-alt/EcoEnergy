package com.ecoenergy.ecoenergyapi.infrastructure.energyapi;

import com.ecoenergy.ecoenergyapi.config.EnergyConfig;
import com.ecoenergy.ecoenergyapi.domain.energy.ForecastData;
import com.ecoenergy.ecoenergyapi.domain.energy.FuelType;
import com.ecoenergy.ecoenergyapi.domain.energy.OneInterval;
import com.ecoenergy.ecoenergyapi.domain.exception.ErrorCodes;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.*;

public class CarbonIntensityApiTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    @Test
    public void shouldConnectFetchAndMapForecastDataUsingUtcPathWithoutEncodedColons() {
        String payload = """
                {
                  "data": [
                    {
                      "from": "2026-12-01T10:00Z",
                      "to": "2026-12-01T10:30Z",
                      "generationmix": [
                        {"fuel": "wind", "perc": 60.0},
                        {"fuel": "gas", "perc": 40.0}
                      ]
                    }
                  ]
                }
                """;
        wireMock.stubFor(get(urlEqualTo("/generation/2026-12-01T10:00Z/2026-12-01T10:30Z"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(payload)));

        RestClient client = new EnergyConfig().restClient(wireMock.baseUrl());
        CarbonIntensityApi api = new CarbonIntensityApi(client);

        ForecastData result = api.getForecast(Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T10:30:00Z"));

        wireMock.verify(1, getRequestedFor(urlEqualTo("/generation/2026-12-01T10:00Z/2026-12-01T10:30Z")));
        assertFalse(result.cache());
        assertEquals(1, result.intervals().size());
        OneInterval slot = result.intervals().get(0);
        assertEquals(60.0, slot.percentageFor(FuelType.WIND));
        assertEquals(40.0, slot.percentageFor(FuelType.GAS));
        assertEquals(60.0, slot.cleanEnergyPercentage());
    }

    @Test
    public void shouldThrowExternalForecastUnavailableWhenServerIsUnreachable() {
        WireMockServer closedServer = new WireMockServer(wireMockConfig().dynamicPort());
        closedServer.start();
        String deadBaseUrl = closedServer.baseUrl();
        closedServer.stop();

        RestClient client = new EnergyConfig().restClient(deadBaseUrl);
        CarbonIntensityApi api = new CarbonIntensityApi(client);

        try {
            api.getForecast(Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T11:00:00Z"));
            fail("Expected ExternalForecastUnavailableException");
        } catch (ExternalForecastUnavailableException ex) {
            assertEquals(ErrorCodes.FORECAST_UNAVAILABLE, ex.getErrorcode());
            assertNotNull(ex.getCause());
        }
    }

    @Test
    public void shouldThrowExternalForecastUnavailableWhenReadTimeoutExpires() {
        wireMock.stubFor(get(urlEqualTo("/generation/2026-12-01T10:00Z/2026-12-01T11:00Z"))
                .willReturn(aResponse().withStatus(200).withFixedDelay(500).withBody("{\"data\":[]}")));

        SimpleClientHttpRequestFactory fastTimeoutFactory = new SimpleClientHttpRequestFactory();
        fastTimeoutFactory.setConnectTimeout(Duration.ofMillis(200));
        fastTimeoutFactory.setReadTimeout(Duration.ofMillis(200));
        RestClient client = RestClient.builder().baseUrl(wireMock.baseUrl()).requestFactory(fastTimeoutFactory).build();
        CarbonIntensityApi api = new CarbonIntensityApi(client);

        try {
            api.getForecast(Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T11:00:00Z"));
            fail("Expected ExternalForecastUnavailableException");
        } catch (ExternalForecastUnavailableException ex) {
            assertEquals(ErrorCodes.FORECAST_UNAVAILABLE, ex.getErrorcode());
            assertNotNull(ex.getCause());
        }
    }

    @Test
    public void shouldRejectNullClientOrInvalidTimeRange() {
        try {
            new CarbonIntensityApi(null);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }

        CarbonIntensityApi api = new CarbonIntensityApi(new EnergyConfig().restClient(wireMock.baseUrl()));
        Instant time = Instant.parse("2026-12-01T10:00:00Z");
        try {
            api.getForecast(time, time);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException ignored) {
        }
    }
}
