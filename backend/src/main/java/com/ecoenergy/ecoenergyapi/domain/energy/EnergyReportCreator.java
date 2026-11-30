package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EnergyReportCreator {
    private static final int SLOTS = 48;
    private static final ZoneId UK_ZONE = ZoneId.of("Europe/London");

    private final EnergyForecast energyforecast;
    private final Clock clock;

    public EnergyReportCreator(EnergyForecast energyforecast, Clock clock) {
        if (energyforecast == null || clock == null) {
            throw new IllegalArgumentException();
        }
        this.energyforecast = energyforecast;
        this.clock = clock;
    }

    public ThreeDayEnergyReport createEnergyReport() {
        LocalDate today = LocalDate.now(clock.withZone(UK_ZONE));
        LocalDate tomorrow = today.plusDays(1);
        LocalDate dayaftertomorrow = today.plusDays(2);
        Instant from = today.atStartOfDay(UK_ZONE).toInstant();
        Instant to = today.plusDays(3).atStartOfDay(UK_ZONE).toInstant();

        ForecastData datapackage = energyforecast.getForecast(from, to);

        List<OneInterval>todaylist = new ArrayList<>();
        List<OneInterval> tomorrowlist = new ArrayList<>();
        List<OneInterval> dayaftertomorrowlist =  new ArrayList<>();

        for(int i = 0; i < datapackage.intervals().size(); i++){
            OneInterval interval = datapackage.intervals().get(i);
            LocalDate slotdate = interval.timeinterval().left().atZone(UK_ZONE).toLocalDate();
            if(slotdate.equals(today)){
                todaylist.add(interval);
            }else if(slotdate.equals(tomorrow)){
                tomorrowlist.add(interval);
            }else if(slotdate.equals(dayaftertomorrow)){
                dayaftertomorrowlist.add(interval);
            }
        }
        DailyEnergyReport todayreport = countDailyReport(today, todaylist);
        DailyEnergyReport tommorowreport = countDailyReport(tomorrow, tomorrowlist);
        DailyEnergyReport dayaftertommorowreport = countDailyReport(dayaftertomorrow, dayaftertomorrowlist);
        List<DailyEnergyReport> days = List.of(todayreport, tommorowreport, dayaftertommorowreport);
        LocalDate cleanestday = null;
        double bestclean = -1.0;
        boolean partialdata = false;
        for (int i = 0; i < days.size(); i++) {
            DailyEnergyReport report = days.get(i);
            if (!report.complete()) {
                partialdata = true;
            }
            if (report.slotscount() > 0 && report.cleanenergypercentage() > bestclean) {
                bestclean = report.cleanenergypercentage();
                cleanestday = report.currentdate();
            }
        }

        return new ThreeDayEnergyReport(days, cleanestday, partialdata, datapackage.cache());
    }

    private DailyEnergyReport countDailyReport(LocalDate date, List<OneInterval> dayinterval) {
        Map<FuelType, Double> shares = new HashMap<>();
        if (dayinterval.isEmpty()) {
            for (FuelType fuel : FuelType.values()) {
                shares.put(fuel, 0.0);
            }
            return new DailyEnergyReport(date, shares, 0.0, 0, false);
        }

        for (FuelType fuel : FuelType.values()) {
            double fuelsum = 0.0;
            for (OneInterval interval : dayinterval) {
                fuelsum += interval.percentageFor(fuel);
            }
            shares.put(fuel, roundTwoDecimals(fuelsum / dayinterval.size()));
        }

        double cleansum = 0.0;
        for (OneInterval interval : dayinterval) {
            cleansum += interval.cleanEnergyPercentage();
        }
        double cleanAverage = roundTwoDecimals(cleansum / dayinterval.size());
        boolean complete = dayinterval.size() >= SLOTS;

        return new DailyEnergyReport(date, shares, cleanAverage, dayinterval.size(), complete);
    }

    private static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
