package com.daena.backend.currency.controller;

import com.daena.backend.currency.dto.CurrencyDTO;
import com.daena.backend.currency.dto.CurrencyDetectionResponse;
import com.daena.backend.currency.service.CurrencyService;
import com.daena.backend.currency.service.ExchangeRateService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/currency")
public class CurrencyController {

    private static final Logger log = LoggerFactory.getLogger(CurrencyController.class);

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private ExchangeRateService exchangeRateService;

    /**
     * Main currency detection endpoint
     * Called by frontend on page load to determine visitor's currency
     * GET /api/currency
     */
    @GetMapping
    public ResponseEntity<CurrencyDetectionResponse> detectCurrency(HttpServletRequest request) {
        String ipAddress = extractRealIp(request);
        log.info("Currency detection request from IP: {}", ipAddress);
        
        CurrencyDetectionResponse response = currencyService.detectCurrency(ipAddress);
        return ResponseEntity.ok(response);
    }

    /**
     * Get specific exchange rate
     * GET /api/currency/rate/{targetCurrency}
     */
    @GetMapping("/rate/{targetCurrency}")
    public ResponseEntity<Map<String, Object>> getExchangeRate(@PathVariable String targetCurrency) {
        BigDecimal rate = exchangeRateService.getRate(targetCurrency);
        
        return ResponseEntity.ok(Map.of(
            "fromCurrency", "NPR",
            "toCurrency", targetCurrency.toUpperCase(),
            "rate", rate,
            "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * Get all exchange rates
     * GET /api/currency/rates
     */
    @GetMapping("/rates")
    public ResponseEntity<Map<String, BigDecimal>> getAllRates() {
        Map<String, BigDecimal> rates = exchangeRateService.getAllRates();
        return ResponseEntity.ok(rates);
    }

    /**
     * Force refresh exchange rates (admin only - would typically be secured)
     * POST /api/currency/refresh-rates
     */
    @PostMapping("/refresh-rates")
    public ResponseEntity<Map<String, Object>> refreshRates() {
        log.info("Manual exchange rate refresh requested");
        Map<String, BigDecimal> freshRates = exchangeRateService.refreshRates();
        
        return ResponseEntity.ok(Map.of(
            "message", "Exchange rates refreshed successfully",
            "ratesCount", freshRates.size(),
            "rates", freshRates
        ));
    }

    /**
     * Get base currency (NPR)
     * GET /api/currency/base
     */
    @GetMapping("/base")
    public ResponseEntity<CurrencyDTO> getBaseCurrency() {
        return ResponseEntity.ok(currencyService.getBaseCurrency());
    }

    /**
     * Get all active currencies
     * GET /api/currency/active
     */
    @GetMapping("/active")
    public ResponseEntity<List<CurrencyDTO>> getActiveCurrencies() {
        return ResponseEntity.ok(currencyService.getAllActiveCurrencies());
    }

    /**
     * Get Stripe-supported currencies
     * GET /api/currency/stripe-supported
     */
    @GetMapping("/stripe-supported")
    public ResponseEntity<List<CurrencyDTO>> getStripeSupportedCurrencies() {
        return ResponseEntity.ok(currencyService.getStripeSupportedCurrencies());
    }

    // ── Helper methods ────────────────────────────────────────────────────

    /**
     * Extract real IP address from request headers
     * Priority: cf-connecting-ip > x-forwarded-for > x-real-ip > remoteAddr
     */
    private String extractRealIp(HttpServletRequest request) {
        // Cloudflare
        String ip = request.getHeader("cf-connecting-ip");
        if (ip != null && !ip.isEmpty()) {
            log.debug("IP from cf-connecting-ip: {}", ip);
            return ip.split(",")[0].trim();
        }

        // Standard proxy header
        ip = request.getHeader("x-forwarded-for");
        if (ip != null && !ip.isEmpty()) {
            log.debug("IP from x-forwarded-for: {}", ip);
            return ip.split(",")[0].trim();
        }

        // Another common header
        ip = request.getHeader("x-real-ip");
        if (ip != null && !ip.isEmpty()) {
            log.debug("IP from x-real-ip: {}", ip);
            return ip.trim();
        }

        // Direct connection
        ip = request.getRemoteAddr();
        log.debug("IP from remoteAddr: {}", ip);
        return ip;
    }
}
