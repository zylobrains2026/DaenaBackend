package com.daena.backend.currency.service;

import com.daena.backend.currency.dto.CurrencyDTO;
import com.daena.backend.currency.dto.CurrencyDetectionResponse;

import java.util.List;

public interface CurrencyService {
    
    /**
     * Detect currency based on visitor's IP address
     * Uses geo-IP lookup and falls back to NPR if detection fails
     */
    CurrencyDetectionResponse detectCurrency(String ipAddress);
    
    /**
     * Get the base currency (NPR)
     */
    CurrencyDTO getBaseCurrency();
    
    /**
     * Get all active currencies
     */
    List<CurrencyDTO> getAllActiveCurrencies();
    
    /**
     * Get all Stripe-supported currencies
     */
    List<CurrencyDTO> getStripeSupportedCurrencies();
    
    /**
     * Check if a currency is supported by Stripe
     */
    boolean isStripeSupported(String currencyCode);
    
    /**
     * Check if a currency is zero-decimal (JPY, KRW, etc.)
     */
    boolean isZeroDecimal(String currencyCode);
    
    /**
     * Resolve the actual charge currency for Stripe
     * Falls back to USD if detected currency is not Stripe-supported
     */
    String resolveChargeCurrency(String detectedCurrency);
}
