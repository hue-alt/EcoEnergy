package com.ecoenergy.ecoenergyapi.infrastructure.energyapi;

import com.ecoenergy.ecoenergyapi.domain.energy.EnergyForecast;
import com.ecoenergy.ecoenergyapi.domain.energy.ForecastData;
import com.ecoenergy.ecoenergyapi.domain.energy.OneInterval;
import com.ecoenergy.ecoenergyapi.domain.exception.ExternalForecastUnavailableException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Primary
@Component
public class CachedEnergyForecast implements EnergyForecast {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(15);
    private final EnergyForecast inquiry;
    private final Cache<CacheKey, List<OneInterval>> freshcache;
    private final Map<CacheKey, List<OneInterval>> backupdata = new ConcurrentHashMap<>();
    private volatile List<OneInterval> lastknownintervals;

    @Autowired
    public CachedEnergyForecast(@Qualifier("carbonIntensityApi") EnergyForecast inquiry) {
        if (inquiry == null) {
            throw new IllegalArgumentException("inquiry must not be null");
        }
        this.inquiry = inquiry;
        this.freshcache = buildCache(DEFAULT_TTL, Ticker.systemTicker());
    }

    public CachedEnergyForecast(EnergyForecast inquiry, Duration cacheTtl, Ticker ticker) {
        if (inquiry == null || cacheTtl == null || cacheTtl.isNegative() || ticker == null) {
            throw new IllegalArgumentException("inquiry, non-negative cacheTtl, and ticker are required");
        }
        this.inquiry = inquiry;
        this.freshcache = buildCache(cacheTtl, ticker);
    }

    @Override
    public ForecastData getForecast(Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new IllegalArgumentException("from and to must form a non-empty interval");
        }
        CacheKey key = new CacheKey(from.truncatedTo(ChronoUnit.MINUTES), to.truncatedTo(ChronoUnit.MINUTES));
        List<OneInterval> cached = freshcache.getIfPresent(key);
        if (cached != null) {
            return new ForecastData(cached, false);
        }
        try {
            ForecastData fresh = inquiry.getForecast(from, to);
            List<OneInterval> intervals = fresh.intervals();
            freshcache.put(key, intervals);
            if (!intervals.isEmpty()) {
                backupdata.put(key, intervals);
                lastknownintervals = intervals;
            }
            return new ForecastData(intervals, fresh.cache());
        } catch (ExternalForecastUnavailableException ex) {
            List<OneInterval> backup = findBackupData(key);
            if (backup != null) {
                return new ForecastData(backup, true);
            }
            throw ex;
        }
    }

    private List<OneInterval> findBackupData(CacheKey key) {
        List<OneInterval> forKey = backupdata.get(key);
        if (forKey != null) {
            return forKey;
        }
        return lastknownintervals;
    }

    private static Cache<CacheKey, List<OneInterval>> buildCache(Duration cacheTtl, Ticker ticker) {
        return Caffeine.newBuilder().expireAfterWrite(cacheTtl).ticker(ticker).build();
    }

    private record CacheKey(Instant from, Instant to) {

    }
}
