package com.daena.backend.currency.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CurrencyDetectionResponse {
    private String currency;    // ISO code (USD, EUR, NPR, etc.)
    private BigDecimal rate;    // 1 NPR = X target currency
    private String symbol;      // $, €, Rs., etc.
    private String country;     // US, NP, GB, etc.
    private LocalDateTime updatedAt; // When rate was fetched

    public CurrencyDetectionResponse() {
    }

    public CurrencyDetectionResponse(String currency, BigDecimal rate, String symbol,
                                    String country, LocalDateTime updatedAt) {
        this.currency = currency;
        this.rate = rate;
        this.symbol = symbol;
        this.country = country;
        this.updatedAt = updatedAt;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
