package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.energy.ChargingWindowFinder;
import com.ecoenergy.ecoenergyapi.domain.energy.ChargingWindowResult;
import com.ecoenergy.ecoenergyapi.domain.energy.EnergyReportCreator;
import com.ecoenergy.ecoenergyapi.domain.energy.ThreeDayEnergyReport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class EnergyController {
    private final EnergyReportCreator energyReportCreator;
    private final ChargingWindowFinder bestwindow;

    public EnergyController(EnergyReportCreator energyReportCreator, ChargingWindowFinder bestwindow) {
        this.energyReportCreator = energyReportCreator;
        this.bestwindow = bestwindow;
    }

    @GetMapping("/energy-mix")
    public ThreeDayEnergyReport energyReport() {
        return energyReportCreator.createEnergyReport();
    }

    @GetMapping("/charging-window")
    public ChargingWindowResult bestWindow(@RequestParam int hours) {
        return bestwindow.findBestWindow(hours);
    }
}
