package com.daena.backend.currency.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

public class StripeMinorUnitsUtil {

    private static final Logger log = LoggerFactory.getLogger(StripeMinorUnitsUtil.class);
    
    /**
     * Convert NPR amount to Stripe minor units (cents for most currencies, whole units for JPY/KRW)
     * 
     * @param nprAmount Amount in Nepalese Rupees
     * @param exchangeRate 1 NPR = X target currency
     * @param targetCurrency ISO code (USD, EUR, JPY, etc.)
     * @return Amount in minor units for Stripe
     */
    public static long toMinorUnits(BigDecimal nprAmount, BigDecimal exchangeRate, String targetCurrency) {
        if (nprAmount == null || exchangeRate == null || targetCurrency == null) {
            throw new IllegalArgumentException("All parameters must be non-null");
        }
        
        // Convert NPR to target currency
        BigDecimal converted = nprAmount.multiply(exchangeRate);
        
        // Check if zero-decimal currency (JPY, KRW, etc.)
        boolean isZeroDecimal = CurrencyConstants.ZERO_DECIMAL_CURRENCIES.contains(targetCurrency.toUpperCase());
        
        if (isZeroDecimal) {
            // For zero-decimal currencies, just round to nearest whole unit
            long minorUnits = converted.setScale(0, RoundingMode.HALF_UP).longValue();
            log.debug("Converted {} NPR to {} {} (zero-decimal)", nprAmount, minorUnits, targetCurrency);
            return minorUnits;
        } else {
            // For standard currencies, multiply by 100 to get cents
            BigDecimal inCents = converted.multiply(BigDecimal.valueOf(100));
            long minorUnits = inCents.setScale(0, RoundingMode.HALF_UP).longValue();
            log.debug("Converted {} NPR to {} cents of {}", nprAmount, minorUnits, targetCurrency);
            return minorUnits;
        }
    }
    
    /**
     * Format Stripe minor units as human-readable currency string
     * 
     * @param minorUnits Amount in Stripe minor units
     * @param currencyCode ISO code
     * @return Formatted string like "$90.24" or "¥1,420"
     */
    public static String formatChargeAmount(long minorUnits, String currencyCode) {
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            return String.valueOf(minorUnits);
        }
        
        String upper = currencyCode.toUpperCase();
        boolean isZeroDecimal = CurrencyConstants.ZERO_DECIMAL_CURRENCIES.contains(upper);
        
        try {
            Currency currency = Currency.getInstance(upper);
            NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
            formatter.setCurrency(currency);
            
            if (isZeroDecimal) {
                // For JPY, KRW: minor units ARE the display amount
                formatter.setMaximumFractionDigits(0);
                formatter.setMinimumFractionDigits(0);
                return formatter.format(minorUnits);
            } else {
                // For USD, EUR, GBP: divide by 100 to get decimal amount
                BigDecimal amount = BigDecimal.valueOf(minorUnits).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                return formatter.format(amount);
            }
            
        } catch (Exception e) {
            log.error("Failed to format currency {} with amount {}", currencyCode, minorUnits, e);
            
            // Fallback: manual formatting with symbol
            String symbol = CurrencyConstants.CURRENCY_SYMBOLS.getOrDefault(upper, upper + " ");
            
            if (isZeroDecimal) {
                return symbol + String.format("%,d", minorUnits);
            } else {
                BigDecimal amount = BigDecimal.valueOf(minorUnits).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                return symbol + String.format("%,.2f", amount);
            }
        }
    }
    
    /**
     * Calculate what amount in NPR would result in the given minor units
     * Useful for reverse calculations
     */
    public static BigDecimal fromMinorUnits(long minorUnits, BigDecimal exchangeRate, String targetCurrency) {
        if (exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Exchange rate must be non-zero");
        }
        
        boolean isZeroDecimal = CurrencyConstants.ZERO_DECIMAL_CURRENCIES.contains(targetCurrency.toUpperCase());
        
        BigDecimal targetAmount;
        if (isZeroDecimal) {
            targetAmount = BigDecimal.valueOf(minorUnits);
        } else {
            targetAmount = BigDecimal.valueOf(minorUnits).divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        }
        
        // Divide by exchange rate to get NPR
        return targetAmount.divide(exchangeRate, 2, RoundingMode.HALF_UP);
    }
    
    private StripeMinorUnitsUtil() {
        // Utility class
    }
}
