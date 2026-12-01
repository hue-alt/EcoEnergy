package com.ecoenergy.ecoenergyapi.infrastructure.energyapi;

import com.ecoenergy.ecoenergyapi.domain.energy.EnergyForecast;
import com.ecoenergy.ecoenergyapi.domain.energy.ForecastData;
import com.ecoenergy.ecoenergyapi.domain.energy.FuelType;
import com.ecoenergy.ecoenergyapi.domain.energy.OneInterval;
import com.ecoenergy.ecoenergyapi.domain.energy.TimeInterval;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class CarbonIntensityApi implements EnergyForecast {

    private static final DateTimeFormatter API_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC);

    private final RestClient restClient;

    public CarbonIntensityApi(RestClient restClient) {
        if (restClient == null) {
            throw new IllegalArgumentException("restClient must not be null");
        }
        this.restClient = restClient;
    }

    @Override
    public ForecastData getForecast(Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new IllegalArgumentException("from and to must form a non-empty interval");
        }
        String formattedFrom = API_DATE_FORMAT.format(from);
        String formattedTo = API_DATE_FORMAT.format(to);
        String path = "/generation/" + formattedFrom + "/" + formattedTo;
        try {
            CarbonApiResponse response = restClient.get().uri(path).retrieve().body(CarbonApiResponse.class);
            if (response == null || response.data() == null) {
                throw new ExternalForecastUnavailableException("Carbon Intensity API returned an empty response");
            }
            return new ForecastData(mapIntervals(response.data()), false);
        } catch (ExternalForecastUnavailableException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ExternalForecastUnavailableException("Failed to fetch energy forecast from Carbon Intensity API", ex);
        } catch (RuntimeException ex) {
            throw new ExternalForecastUnavailableException("Failed to parse energy forecast from Carbon Intensity API", ex);
        }
    }

    private List<OneInterval> mapIntervals(List<CarbonSlotDto> slots) {
        List<OneInterval> intervals = new ArrayList<>();
        for (CarbonSlotDto slot : slots) {
            if (slot == null || slot.from() == null || slot.to() == null) {
                continue;
            }
            TimeInterval interval = new TimeInterval(slot.from().toInstant(), slot.to().toInstant());
            Map<FuelType, Double> shares = mapGenerationMix(slot.generationmix());
            intervals.add(new OneInterval(interval, shares));
        }
        return intervals;
    }

    private Map<FuelType, Double> mapGenerationMix(List<CarbonFuelDto> mix) {
        Map<FuelType, Double> shares = new HashMap<>();
        if (mix == null) {
            return shares;
        }
        for (CarbonFuelDto fuelDto : mix) {
            if (fuelDto == null) {
                continue;
            }
            Optional<FuelType> fuel = FuelType.nameCheck(fuelDto.fuel());
            if (fuel.isPresent()) {
                double current = shares.getOrDefault(fuel.get(), 0.0);
                shares.put(fuel.get(), current + fuelDto.percantage());
            }
        }
        return shares;
    }

    private record CarbonApiResponse(List<CarbonSlotDto> data) {
    }

    private record CarbonSlotDto(OffsetDateTime from, OffsetDateTime to, List<CarbonFuelDto> generationmix) {
    }

    private record CarbonFuelDto(String fuel, double percantage) {
    }
}
