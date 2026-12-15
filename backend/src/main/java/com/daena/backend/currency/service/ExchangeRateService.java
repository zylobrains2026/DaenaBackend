package com.daena.backend.currency.service;

import java.math.BigDecimal;
import java.util.Map;

public interface ExchangeRateService {
    
    /**
     * Get the latest exchange rate from NPR to target currency
     * Returns live rate if cache is stale (>1 hour old)
     */
    BigDecimal getRate(String targetCurrency);
    
    /**
     * Get all exchange rates from NPR to all supported currencies
     * Cached for 1 hour
     */
    Map<String, BigDecimal> getAllRates();
    
    /**
     * Force refresh rates from external API (open.er-api.com)
     * Updates both in-memory cache and database
     */
    Map<String, BigDecimal> refreshRates();
    
    /**
     * Check if cache is still valid (less than 1 hour old)
     */
    boolean isCacheValid();
    
    /**
     * Clear in-memory cache (useful for testing)
     */
    void clearCache();
}
