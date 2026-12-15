package com.daena.backend.stripe.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CheckoutSessionRequest {
    private String userId;
    private String currency;
    private List<OrderItem> items;
    private ShippingDetails shipping;
    private String successUrl;
    private String cancelUrl;
    
    @Data
    @Builder
    public static class OrderItem {
        private String productId;
        private String productName;
        private String variantId;
        private String size;
        private String color;
        private Integer quantity;
        private BigDecimal unitPriceNpr;  // Price in NPR
    }
    
    @Data
    @Builder
    public static class ShippingDetails {
        private String fullName;
        private String email;
        private String phone;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String postalCode;
        private String country;
        private String shippingSpeed;  // "economy" or "express"
    }
}
