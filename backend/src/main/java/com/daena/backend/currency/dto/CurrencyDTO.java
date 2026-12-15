package com.daena.backend.currency.dto;

public class CurrencyDTO {
    private String code;
    private String name;
    private String symbol;
    private Boolean isBaseCurrency;
    private Boolean isActive;
    private Boolean isStripeSupported;
    private Boolean isZeroDecimal;
    private Integer decimalPlaces;

    public CurrencyDTO() {
    }

    public CurrencyDTO(String code, String name, String symbol, Boolean isBaseCurrency,
                      Boolean isActive, Boolean isStripeSupported, Boolean isZeroDecimal,
                      Integer decimalPlaces) {
        this.code = code;
        this.name = name;
        this.symbol = symbol;
        this.isBaseCurrency = isBaseCurrency;
        this.isActive = isActive;
        this.isStripeSupported = isStripeSupported;
        this.isZeroDecimal = isZeroDecimal;
        this.decimalPlaces = decimalPlaces;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public Boolean getIsBaseCurrency() {
        return isBaseCurrency;
    }

    public void setIsBaseCurrency(Boolean isBaseCurrency) {
        this.isBaseCurrency = isBaseCurrency;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Boolean getIsStripeSupported() {
        return isStripeSupported;
    }

    public void setIsStripeSupported(Boolean isStripeSupported) {
        this.isStripeSupported = isStripeSupported;
    }

    public Boolean getIsZeroDecimal() {
        return isZeroDecimal;
    }

    public void setIsZeroDecimal(Boolean isZeroDecimal) {
        this.isZeroDecimal = isZeroDecimal;
    }

    public Integer getDecimalPlaces() {
        return decimalPlaces;
    }

    public void setDecimalPlaces(Integer decimalPlaces) {
        this.decimalPlaces = decimalPlaces;
    }
}
