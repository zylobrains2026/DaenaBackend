package com.daena.backend.order.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class OrderResponse {
    private String id;
    private String orderNumber;
    private String email;
    private String phone;
    
    // Shipping
    private Object shippingAddress;    // Map<String,Object> — always serializes as plain JSON
    private String shippingCountry;
    private String shippingSpeed;
    private String trackingNumber;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveredAt;
    
    // Financials
    private BigDecimal subtotal;
    private BigDecimal shippingCost;
    private BigDecimal total;
    private String currency;
    private BigDecimal appliedTierDiscount;
    
    // Payment
    private String paymentProvider;
    private String paymentStatus;
    private String paymentMethod;
    private String paymentScreenshotUrl;
    
    // Stripe (for display only)
    private Long chargeAmount;
    private String chargeCurrency;
    private BigDecimal fxRate;
    
    // Status
    private String orderStatus;
    private String orderSource;
    private String customerNotes;
    
    // Flags
    private Boolean isCustomTailoring;
    private Boolean isSpecialOrder;
    
    // Items
    private List<OrderItemResponse> items;
    
    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    @Data
    @Builder
    public static class OrderItemResponse {
        private String id;
        private String productId;
        private String variantId;
        private String productName;
        private String variantDetails;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal subtotal;
        private Boolean wasOutOfStock;
    }
}
