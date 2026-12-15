package com.daena.backend.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class CheckoutResponse {
    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("order_number")
    private String orderNumber;

    @JsonProperty("session_url")
    private String paymentUrl;         // Stripe checkout URL

    @JsonProperty("payment_provider")
    private String paymentProvider;    // "stripe", "manual_qr", "in_store"

    @JsonProperty("qr_details")
    private Object qrDetails;          // QR payment instructions for Nepal

    @JsonProperty("token")
    private String accessToken;        // For guest order tracking

    public CheckoutResponse() {
    }

    public CheckoutResponse(String orderId, String orderNumber, String paymentUrl,
                           String paymentProvider, Object qrDetails, String accessToken) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.paymentUrl = paymentUrl;
        this.paymentProvider = paymentProvider;
        this.qrDetails = qrDetails;
        this.accessToken = accessToken;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getPaymentUrl() {
        return paymentUrl;
    }

    public void setPaymentUrl(String paymentUrl) {
        this.paymentUrl = paymentUrl;
    }

    public String getPaymentProvider() {
        return paymentProvider;
    }

    public void setPaymentProvider(String paymentProvider) {
        this.paymentProvider = paymentProvider;
    }

    public Object getQrDetails() {
        return qrDetails;
    }

    public void setQrDetails(Object qrDetails) {
        this.qrDetails = qrDetails;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
}
