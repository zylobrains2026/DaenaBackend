package com.daena.backend.stripe.dto;

import java.math.BigDecimal;

public class CheckoutSessionResponse {
    private String sessionId;
    private String sessionUrl;
    private String orderId;
    private String paymentIntentId;
    private Long chargeAmount;        // Stripe minor units
    private String chargeCurrency;
    private BigDecimal fxRate;        // 1 NPR = X charge currency
    private String fxRateAt;
    private Long expiresAt;           // Unix timestamp
    private String status;

    public CheckoutSessionResponse() {
    }

    public CheckoutSessionResponse(String sessionId, String sessionUrl, String orderId, String paymentIntentId, Long chargeAmount, String chargeCurrency, BigDecimal fxRate, String fxRateAt, Long expiresAt, String status) {
        this.sessionId = sessionId;
        this.sessionUrl = sessionUrl;
        this.orderId = orderId;
        this.paymentIntentId = paymentIntentId;
        this.chargeAmount = chargeAmount;
        this.chargeCurrency = chargeCurrency;
        this.fxRate = fxRate;
        this.fxRateAt = fxRateAt;
        this.expiresAt = expiresAt;
        this.status = status;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionUrl() {
        return sessionUrl;
    }

    public void setSessionUrl(String sessionUrl) {
        this.sessionUrl = sessionUrl;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getPaymentIntentId() {
        return paymentIntentId;
    }

    public void setPaymentIntentId(String paymentIntentId) {
        this.paymentIntentId = paymentIntentId;
    }

    public Long getChargeAmount() {
        return chargeAmount;
    }

    public void setChargeAmount(Long chargeAmount) {
        this.chargeAmount = chargeAmount;
    }

    public String getChargeCurrency() {
        return chargeCurrency;
    }

    public void setChargeCurrency(String chargeCurrency) {
        this.chargeCurrency = chargeCurrency;
    }

    public BigDecimal getFxRate() {
        return fxRate;
    }

    public void setFxRate(BigDecimal fxRate) {
        this.fxRate = fxRate;
    }

    public String getFxRateAt() {
        return fxRateAt;
    }

    public void setFxRateAt(String fxRateAt) {
        this.fxRateAt = fxRateAt;
    }

    public Long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
