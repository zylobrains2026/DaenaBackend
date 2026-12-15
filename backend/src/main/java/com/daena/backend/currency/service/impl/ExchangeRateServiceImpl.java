package com.daena.backend.currency.service.impl;

import com.daena.backend.currency.dto.ExchangeRateApiResponse;
import com.daena.backend.currency.model.ExchangeRate;
import com.daena.backend.currency.repository.ExchangeRateRepository;
import com.daena.backend.currency.service.ExchangeRateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateServiceImpl.class);
    private static final String EXCHANGE_RATE_API_URL = "https://open.er-api.com/v6/latest/NPR";
    private static final String BASE_CURRENCY = "NPR";
    private static final long CACHE_TTL_HOURS = 1;
    
    // In-memory cache
    private final Map<String, BigDecimal> rateCache = new ConcurrentHashMap<>();
    private LocalDateTime cacheTimestamp = null;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    @Autowired
    private RestTemplate restTemplate;

    @Override
    public BigDecimal getRate(String targetCurrency) {
        if (targetCurrency == null || targetCurrency.trim().isEmpty()) {
            return BigDecimal.ONE;
        }
        
        String upperCurrency = targetCurrency.trim().toUpperCase();
        
        // NPR to NPR is always 1
        if (BASE_CURRENCY.equals(upperCurrency)) {
            return BigDecimal.ONE;
        }

        // Check cache first
        if (isCacheValid() && rateCache.containsKey(upperCurrency)) {
            log.debug("Returning cached rate for {}: {}", upperCurrency, rateCache.get(upperCurrency));
            return rateCache.get(upperCurrency);
        }

        // Cache miss or stale - refresh
        log.info("Cache miss or stale for {}. Refreshing rates...", upperCurrency);
        Map<String, BigDecimal> freshRates = refreshRates();
        
        return freshRates.getOrDefault(upperCurrency, BigDecimal.ONE);
    }

    @Override
    public Map<String, BigDecimal> getAllRates() {
        if (isCacheValid() && !rateCache.isEmpty()) {
            log.debug("Returning all cached rates (size: {})", rateCache.size());
            return new HashMap<>(rateCache);
        }

        log.info("Cache invalid or empty. Refreshing all rates...");
        return refreshRates();
    }

    @Override
    public Map<String, BigDecimal> refreshRates() {
        try {
            log.info("Fetching exchange rates from: {}", EXCHANGE_RATE_API_URL);
            
            ExchangeRateApiResponse response = restTemplate.getForObject(
                EXCHANGE_RATE_API_URL, 
                ExchangeRateApiResponse.class
            );

            if (response == null || response.getRates() == null || response.getRates().isEmpty()) {
                log.warn("Exchange rate API returned empty response. Using fallback rates.");
                return loadFallbackRates();
            }

            log.info("Successfully fetched {} exchange rates", response.getRates().size());
            
            // Update cache
            rateCache.clear();
            rateCache.putAll(response.getRates());
            cacheTimestamp = LocalDateTime.now();

            // Persist to database (async would be better, but keeping it simple)
            persistRatesToDatabase(response.getRates());

            return new HashMap<>(rateCache);

        } catch (Exception e) {
            log.error("Failed to fetch exchange rates from API", e);
            
            // Try to load from database as fallback
            return loadFallbackRates();
        }
    }

    @Override
    public boolean isCacheValid() {
        if (cacheTimestamp == null || rateCache.isEmpty()) {
            return false;
        }

        long hoursSinceCache = ChronoUnit.HOURS.between(cacheTimestamp, LocalDateTime.now());
        boolean valid = hoursSinceCache < CACHE_TTL_HOURS;
        
        log.debug("Cache age: {} hours. Valid: {}", hoursSinceCache, valid);
        return valid;
    }

    @Override
    public void clearCache() {
        log.info("Clearing exchange rate cache");
        rateCache.clear();
        cacheTimestamp = null;
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private void persistRatesToDatabase(Map<String, BigDecimal> rates) {
        try {
            LocalDateTime now = LocalDateTime.now();
            
            for (Map.Entry<String, BigDecimal> entry : rates.entrySet()) {
                ExchangeRate rate = new ExchangeRate();
                rate.setFromCurrency(BASE_CURRENCY);
                rate.setToCurrency(entry.getKey());
                rate.setRate(entry.getValue());
                rate.setRateDate(now);
                rate.setSource("open.er-api.com");
                rate.setIsActive(true);
                
                exchangeRateRepository.save(rate);
            }
            
            log.info("Persisted {} exchange rates to database", rates.size());
            
        } catch (Exception e) {
            log.error("Failed to persist exchange rates to database", e);
            // Non-critical - cache is already updated
        }
    }

    private Map<String, BigDecimal> loadFallbackRates() {
        log.info("Loading fallback rates from database...");
        
        try {
            LocalDateTime oneWeekAgo = LocalDateTime.now().minusWeeks(1);
            var recentRates = exchangeRateRepository.findRecentRatesFrom(BASE_CURRENCY, oneWeekAgo);
            
            if (!recentRates.isEmpty()) {
                Map<String, BigDecimal> fallbackRates = new HashMap<>();
                
                // Get the most recent rate for each currency
                Map<String, ExchangeRate> latestByCurrency = new HashMap<>();
                for (ExchangeRate rate : recentRates) {
                    String toCurrency = rate.getToCurrency();
                    if (!latestByCurrency.containsKey(toCurrency) || 
                        rate.getRateDate().isAfter(latestByCurrency.get(toCurrency).getRateDate())) {
                        latestByCurrency.put(toCurrency, rate);
                    }
                }
                
                for (ExchangeRate rate : latestByCurrency.values()) {
                    fallbackRates.put(rate.getToCurrency(), rate.getRate());
                }
                
                log.info("Loaded {} fallback rates from database", fallbackRates.size());
                
                // Update cache
                rateCache.clear();
                rateCache.putAll(fallbackRates);
                cacheTimestamp = LocalDateTime.now();
                
                return fallbackRates;
            }
            
        } catch (Exception e) {
            log.error("Failed to load fallback rates from database", e);
        }
        
        // Ultimate fallback: hardcoded rates
        log.warn("Using hardcoded fallback rates");
        return getHardcodedFallbackRates();
    }

    private Map<String, BigDecimal> getHardcodedFallbackRates() {
        Map<String, BigDecimal> fallback = new HashMap<>();
        
        // These are approximate rates as of late 2024
        fallback.put("USD", new BigDecimal("0.00752"));
        fallback.put("EUR", new BigDecimal("0.00691"));
        fallback.put("GBP", new BigDecimal("0.00596"));
        fallback.put("AUD", new BigDecimal("0.01156"));
        fallback.put("CAD", new BigDecimal("0.01052"));
        fallback.put("SGD", new BigDecimal("0.01009"));
        fallback.put("AED", new BigDecimal("0.02762"));
        fallback.put("CHF", new BigDecimal("0.00665"));
        fallback.put("JPY", new BigDecimal("1.1626"));
        fallback.put("HKD", new BigDecimal("0.05858"));
        fallback.put("NZD", new BigDecimal("0.01279"));
        fallback.put("SEK", new BigDecimal("0.08215"));
        fallback.put("NOK", new BigDecimal("0.08311"));
        fallback.put("DKK", new BigDecimal("0.05157"));
        fallback.put("INR", new BigDecimal("0.6329"));
        fallback.put("CNY", new BigDecimal("0.05445"));
        fallback.put("KRW", new BigDecimal("10.4723"));
        fallback.put("MYR", new BigDecimal("0.03359"));
        fallback.put("THB", new BigDecimal("0.2602"));
        
        return fallback;
    }
}
