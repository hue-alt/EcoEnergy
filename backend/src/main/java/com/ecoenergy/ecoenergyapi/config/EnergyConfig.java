package com.ecoenergy.ecoenergyapi.config;

import com.ecoenergy.ecoenergyapi.domain.energy.ChargingWindowFinder;
import com.ecoenergy.ecoenergyapi.domain.energy.EnergyForecast;
import com.ecoenergy.ecoenergyapi.domain.energy.EnergyReportCreator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class EnergyConfig {
    @Bean
    public RestClient restClient(@Value("${ecoenergy.carbon-api.base-url}") String baseUrl){
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Bean
    public EnergyReportCreator energyReportCreator(EnergyForecast energyforecast, Clock clock){
        return new EnergyReportCreator(energyforecast, clock);
    }

    @Bean
    public ChargingWindowFinder chargingWindowFinder(EnergyForecast energyforecast, Clock clock){
        return new ChargingWindowFinder(energyforecast, clock);
    }
}
