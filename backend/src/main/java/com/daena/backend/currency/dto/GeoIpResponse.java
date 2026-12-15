package com.daena.backend.currency.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class GeoIpResponse {
    private String status;        // "success" or "fail"
    
    @JsonProperty("countryCode")
    private String countryCode;   // "US", "NP", "GB"
    
    private String currency;      // "USD", "NPR", "GBP"

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}
