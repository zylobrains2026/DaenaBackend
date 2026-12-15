package com.daena.backend.currency.service.impl;

import com.daena.backend.currency.dto.CurrencyDTO;
import com.daena.backend.currency.dto.CurrencyDetectionResponse;
import com.daena.backend.currency.dto.GeoIpResponse;
import com.daena.backend.currency.model.Currency;
import com.daena.backend.currency.repository.CurrencyRepository;
import com.daena.backend.currency.service.CurrencyService;
import com.daena.backend.currency.service.ExchangeRateService;
import com.daena.backend.currency.util.CurrencyConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CurrencyServiceImpl implements CurrencyService {

    private static final Logger log = LoggerFactory.getLogger(CurrencyServiceImpl.class);
    private static final String GEO_IP_API_URL = "http://ip-api.com/json/{ip}?fields=status,countryCode,currency";
    private static final String BASE_CURRENCY = "NPR";
    
    @Value("${app.dev.force-currency:}")
    private String devForceCurrency;
    
    @Autowired
    private CurrencyRepository currencyRepository;
    
    @Autowired
    private ExchangeRateService exchangeRateService;
    
    @Autowired
    private RestTemplate restTemplate;

    @Override
    public CurrencyDetectionResponse detectCurrency(String ipAddress) {
        log.info("Detecting currency for IP: {}", ipAddress);
        
        // Dev override for testing
        if (devForceCurrency != null && !devForceCurrency.trim().isEmpty()) {
            String forced = devForceCurrency.trim().toUpperCase();
            log.info("DEV MODE: Forcing currency to {}", forced);
            return buildCurrencyResponse(forced);
        }
        
        // Check if localhost or private IP
        if (isLocalOrPrivateIp(ipAddress)) {
            log.info("Local/private IP detected: {}. Returning NPR default", ipAddress);
            return getNprFallback();
        }
        
        // Try geo-IP lookup
        try {
            String url = GEO_IP_API_URL.replace("{ip}", ipAddress);
            log.debug("Calling geo-IP API: {}", url);
            
            GeoIpResponse geoResponse = restTemplate.getForObject(url, GeoIpResponse.class);
            
            if (geoResponse != null && "success".equals(geoResponse.getStatus())) {
                String detectedCurrency = geoResponse.getCurrency();
                
                log.info("Geo-IP detection successful. Country: {}, Currency: {}", 
                    geoResponse.getCountryCode(), detectedCurrency);
                
                // If detected currency is NPR, return NPR default
                if (BASE_CURRENCY.equals(detectedCurrency)) {
                    return getNprFallback();
                }
                
                // Resolve to Stripe-supported currency
                String chargeCurrency = resolveChargeCurrency(detectedCurrency);
                return buildCurrencyResponse(chargeCurrency, geoResponse.getCountryCode());
            }
            
        } catch (Exception e) {
            log.error("Geo-IP lookup failed for IP: {}", ipAddress, e);
        }
        
        // Final fallback
        log.info("Falling back to NPR default");
        return getNprFallback();
    }

    @Override
    public CurrencyDTO getBaseCurrency() {
        Currency currency = currencyRepository.findByIsBaseCurrencyTrue()
            .orElseThrow(() -> new RuntimeException("Base currency (NPR) not found in database"));
        
        return mapToDTO(currency);
    }

    @Override
    public List<CurrencyDTO> getAllActiveCurrencies() {
        return currencyRepository.findByIsActiveTrue().stream()
            .map(this::mapToDTO)
            .collect(Collectors.toList());
    }

    @Override
    public List<CurrencyDTO> getStripeSupportedCurrencies() {
        return currencyRepository.findByIsStripeSupportedTrue().stream()
            .map(this::mapToDTO)
            .collect(Collectors.toList());
    }

    @Override
    public boolean isStripeSupported(String currencyCode) {
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            return false;
        }
        return CurrencyConstants.STRIPE_CURRENCY_WHITELIST.contains(currencyCode.toUpperCase());
    }

    @Override
    public boolean isZeroDecimal(String currencyCode) {
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            return false;
        }
        return CurrencyConstants.ZERO_DECIMAL_CURRENCIES.contains(currencyCode.toUpperCase());
    }

    @Override
    public String resolveChargeCurrency(String detectedCurrency) {
        if (detectedCurrency == null || detectedCurrency.trim().isEmpty()) {
            return "USD"; // Default fallback
        }
        
        String upper = detectedCurrency.toUpperCase();
        
        // If NPR, return NPR
        if (BASE_CURRENCY.equals(upper)) {
            return BASE_CURRENCY;
        }
        
        // If in Stripe whitelist, use it
        if (CurrencyConstants.STRIPE_CURRENCY_WHITELIST.contains(upper)) {
            return upper;
        }
        
        // Otherwise fall back to USD
        log.info("Currency {} not in Stripe whitelist. Falling back to USD", upper);
        return "USD";
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private CurrencyDetectionResponse buildCurrencyResponse(String currencyCode) {
        return buildCurrencyResponse(currencyCode, null);
    }

    private CurrencyDetectionResponse buildCurrencyResponse(String currencyCode, String countryCode) {
        String resolvedCurrency = currencyCode.toUpperCase();
        BigDecimal rate = exchangeRateService.getRate(resolvedCurrency);
        String symbol = CurrencyConstants.CURRENCY_SYMBOLS.getOrDefault(resolvedCurrency, resolvedCurrency);
        
        CurrencyDetectionResponse response = new CurrencyDetectionResponse();
        response.setCurrency(resolvedCurrency);
        response.setRate(rate);
        response.setSymbol(symbol);
        response.setCountry(countryCode != null ? countryCode : getCountryForCurrency(resolvedCurrency));
        response.setUpdatedAt(LocalDateTime.now());
        
        return response;
    }

    private CurrencyDetectionResponse getNprFallback() {
        CurrencyDetectionResponse response = new CurrencyDetectionResponse();
        response.setCurrency(BASE_CURRENCY);
        response.setRate(BigDecimal.ONE);
        response.setSymbol("Rs.");
        response.setCountry("NP");
        response.setUpdatedAt(LocalDateTime.now());
        
        return response;
    }

    private boolean isLocalOrPrivateIp(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return true;
        }
        
        String trimmed = ip.trim();
        
        return trimmed.equals("127.0.0.1") ||
               trimmed.equals("localhost") ||
               trimmed.equals("0:0:0:0:0:0:0:1") ||
               trimmed.equals("::1") ||
               trimmed.startsWith("192.168.") ||
               trimmed.startsWith("10.") ||
               trimmed.startsWith("172.16.") ||
               trimmed.startsWith("172.17.") ||
               trimmed.startsWith("172.18.") ||
               trimmed.startsWith("172.19.") ||
               trimmed.startsWith("172.20.") ||
               trimmed.startsWith("172.21.") ||
               trimmed.startsWith("172.22.") ||
               trimmed.startsWith("172.23.") ||
               trimmed.startsWith("172.24.") ||
               trimmed.startsWith("172.25.") ||
               trimmed.startsWith("172.26.") ||
               trimmed.startsWith("172.27.") ||
               trimmed.startsWith("172.28.") ||
               trimmed.startsWith("172.29.") ||
               trimmed.startsWith("172.30.") ||
               trimmed.startsWith("172.31.");
    }

    private String getCountryForCurrency(String currencyCode) {
        // Simple mapping - expand as needed
        switch (currencyCode) {
            case "USD": return "US";
            case "EUR": return "EU";
            case "GBP": return "GB";
            case "NPR": return "NP";
            case "INR": return "IN";
            case "AUD": return "AU";
            case "CAD": return "CA";
            case "JPY": return "JP";
            case "CNY": return "CN";
            case "SGD": return "SG";
            case "AED": return "AE";
            case "CHF": return "CH";
            case "HKD": return "HK";
            case "NZD": return "NZ";
            case "SEK": return "SE";
            case "NOK": return "NO";
            case "DKK": return "DK";
            default: return "XX";
        }
    }

    private CurrencyDTO mapToDTO(Currency currency) {
        CurrencyDTO dto = new CurrencyDTO();
        dto.setCode(currency.getCode());
        dto.setName(currency.getName());
        dto.setSymbol(currency.getSymbol());
        dto.setIsBaseCurrency(currency.getIsBaseCurrency());
        dto.setIsActive(currency.getIsActive());
        dto.setIsStripeSupported(currency.getIsStripeSupported());
        dto.setIsZeroDecimal(currency.getIsZeroDecimal());
        dto.setDecimalPlaces(currency.getDecimalPlaces());
        
        return dto;
    }
}
