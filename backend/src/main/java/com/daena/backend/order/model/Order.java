package com.daena.backend.order.model;

import com.daena.backend.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_order_number", columnList = "order_number", unique = true),
    @Index(name = "idx_order_user", columnList = "user_id"),
    @Index(name = "idx_order_email", columnList = "email"),
    @Index(name = "idx_order_status", columnList = "order_status"),
    @Index(name = "idx_order_payment_status", columnList = "payment_status"),
    @Index(name = "idx_order_created", columnList = "created_at"),
    @Index(name = "idx_stripe_session", columnList = "stripe_checkout_session_id"),
    @Index(name = "idx_stripe_intent", columnList = "stripe_payment_intent_id")
})
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber; // DH-2026-0001

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @com.fasterxml.jackson.annotation.JsonIgnore
    private User user; // Null for guest orders

    @Column(nullable = false)
    private String email;

    @Column
    private String phone;

    // ── Shipping Address ──────────────────────────────────────────────────
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping_address", columnDefinition = "jsonb", nullable = false)
    private JsonNode shippingAddress;

    @Column(name = "shipping_country", nullable = false)
    private String shippingCountry = "Nepal";

    @Column(name = "shipping_speed")
    private String shippingSpeed = "standard";

    @Column(name = "shipping_weight_grams")
    private Integer shippingWeightGrams;

    @Column(name = "shipping_billable_weight_grams")
    private Integer shippingBillableWeightGrams;

    @Column(name = "shipping_rate_per_kg", precision = 10, scale = 2)
    private BigDecimal shippingRatePerKg;

    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    // ── Financials ────────────────────────────────────────────────────────
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "shipping_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal shippingCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, length = 10)
    private String currency = "NPR";

    @Column(name = "applied_tier_discount", precision = 10, scale = 2)
    private BigDecimal appliedTierDiscount = BigDecimal.ZERO;

    // ── Payment ───────────────────────────────────────────────────────────
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_provider", nullable = false, length = 20)
    private PaymentProvider paymentProvider;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "payment_method", length = 20)
    private String paymentMethod;

    @Column(name = "stripe_payment_intent_id", unique = true)
    private String stripePaymentIntentId;

    @Column(name = "stripe_checkout_session_id", unique = true)
    private String stripeCheckoutSessionId;

    @Column(name = "charge_amount")
    private Long chargeAmount; // Stripe minor units

    @Column(name = "charge_currency", length = 3)
    private String chargeCurrency;

    @Column(name = "fx_rate", precision = 20, scale = 10)
    private BigDecimal fxRate;

    @Column(name = "fx_rate_at")
    private LocalDateTime fxRateAt;

    @Column(name = "payment_expires_at")
    private LocalDateTime paymentExpiresAt;

    @Column(name = "payment_screenshot_url")
    private String paymentScreenshotUrl;

    // ── Order State ───────────────────────────────────────────────────────
    
    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 20)
    private OrderStatus orderStatus = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_source", nullable = false, length = 20)
    private OrderSource orderSource = OrderSource.ONLINE;

    @Column(name = "customer_notes", columnDefinition = "TEXT")
    private String customerNotes;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    // ── Stock Reservation Flags ───────────────────────────────────────────

    /** True after reserve_order_stock() completes successfully */
    @Column(name = "stock_reserved", nullable = false)
    private Boolean stockReserved = false;

    /** True after stock has been released on cancellation. Default false for new orders. */
    @Column(name = "stock_released", nullable = false)
    private Boolean stockReleased = false;

    // ── Flags ─────────────────────────────────────────────────────────────
    
    @Column(name = "is_custom_tailoring", nullable = false)
    private Boolean isCustomTailoring = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_measurements", columnDefinition = "jsonb")
    private JsonNode customMeasurements;

    @Column(name = "is_special_order", nullable = false)
    private Boolean isSpecialOrder = false;

    // ── In-Store ──────────────────────────────────────────────────────────
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "in_store_discount_percentage")
    private Integer inStoreDiscountPercentage = 0;

    @Column(name = "in_store_discount_amount", precision = 10, scale = 2)
    private BigDecimal inStoreDiscountAmount = BigDecimal.ZERO;

    // ── Timestamps ────────────────────────────────────────────────────────
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.updatedAt == null) {
            this.updatedAt = LocalDateTime.now();
        }
    }

    // ── Relationships ─────────────────────────────────────────────────────
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = jakarta.persistence.FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    // ── Enums ─────────────────────────────────────────────────────────────
    
    public enum PaymentProvider {
        STRIPE,
        MANUAL_QR,
        IN_STORE
    }

    public enum PaymentStatus {
        PENDING,
        PROCESSING,
        SUCCEEDED,
        FAILED,
        REFUNDED
    }

    public enum OrderStatus {
        PENDING,
        CONFIRMED,
        PROCESSING,
        SHIPPED,
        DELIVERED,
        CANCELLED
    }

    public enum OrderSource {
        ONLINE,
        IN_STORE
    }

    // ── Constructors ──────────────────────────────────────────────────────
    
    public Order() {
    }

    // ── Getters and Setters ───────────────────────────────────────────────
    
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public JsonNode getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(JsonNode shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public String getShippingCountry() {
        return shippingCountry;
    }

    public void setShippingCountry(String shippingCountry) {
        this.shippingCountry = shippingCountry;
    }

    public String getShippingSpeed() {
        return shippingSpeed;
    }

    public void setShippingSpeed(String shippingSpeed) {
        this.shippingSpeed = shippingSpeed;
    }

    public Integer getShippingWeightGrams() {
        return shippingWeightGrams;
    }

    public void setShippingWeightGrams(Integer shippingWeightGrams) {
        this.shippingWeightGrams = shippingWeightGrams;
    }

    public Integer getShippingBillableWeightGrams() {
        return shippingBillableWeightGrams;
    }

    public void setShippingBillableWeightGrams(Integer shippingBillableWeightGrams) {
        this.shippingBillableWeightGrams = shippingBillableWeightGrams;
    }

    public BigDecimal getShippingRatePerKg() {
        return shippingRatePerKg;
    }

    public void setShippingRatePerKg(BigDecimal shippingRatePerKg) {
        this.shippingRatePerKg = shippingRatePerKg;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public LocalDateTime getShippedAt() {
        return shippedAt;
    }

    public void setShippedAt(LocalDateTime shippedAt) {
        this.shippedAt = shippedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getShippingCost() {
        return shippingCost;
    }

    public void setShippingCost(BigDecimal shippingCost) {
        this.shippingCost = shippingCost;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getAppliedTierDiscount() {
        return appliedTierDiscount;
    }

    public void setAppliedTierDiscount(BigDecimal appliedTierDiscount) {
        this.appliedTierDiscount = appliedTierDiscount;
    }

    public PaymentProvider getPaymentProvider() {
        return paymentProvider;
    }

    public void setPaymentProvider(PaymentProvider paymentProvider) {
        this.paymentProvider = paymentProvider;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getStripePaymentIntentId() {
        return stripePaymentIntentId;
    }

    public void setStripePaymentIntentId(String stripePaymentIntentId) {
        this.stripePaymentIntentId = stripePaymentIntentId;
    }

    public String getStripeCheckoutSessionId() {
        return stripeCheckoutSessionId;
    }

    public void setStripeCheckoutSessionId(String stripeCheckoutSessionId) {
        this.stripeCheckoutSessionId = stripeCheckoutSessionId;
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

    public LocalDateTime getFxRateAt() {
        return fxRateAt;
    }

    public void setFxRateAt(LocalDateTime fxRateAt) {
        this.fxRateAt = fxRateAt;
    }

    public LocalDateTime getPaymentExpiresAt() {
        return paymentExpiresAt;
    }

    public void setPaymentExpiresAt(LocalDateTime paymentExpiresAt) {
        this.paymentExpiresAt = paymentExpiresAt;
    }

    public String getPaymentScreenshotUrl() {
        return paymentScreenshotUrl;
    }

    public void setPaymentScreenshotUrl(String paymentScreenshotUrl) {
        this.paymentScreenshotUrl = paymentScreenshotUrl;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(OrderStatus orderStatus) {
        this.orderStatus = orderStatus;
    }

    public OrderSource getOrderSource() {
        return orderSource;
    }

    public void setOrderSource(OrderSource orderSource) {
        this.orderSource = orderSource;
    }

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
    }

    public String getAdminNotes() {
        return adminNotes;
    }

    public void setAdminNotes(String adminNotes) {
        this.adminNotes = adminNotes;
    }

    public Boolean getIsCustomTailoring() {
        return isCustomTailoring;
    }

    public void setIsCustomTailoring(Boolean isCustomTailoring) {
        this.isCustomTailoring = isCustomTailoring;
    }

    public Boolean getStockReserved() {
        return stockReserved;
    }

    public void setStockReserved(Boolean stockReserved) {
        this.stockReserved = stockReserved;
    }

    public Boolean getStockReleased() {
        return stockReleased;
    }

    public void setStockReleased(Boolean stockReleased) {
        this.stockReleased = stockReleased;
    }

    public JsonNode getCustomMeasurements() {
        return customMeasurements;
    }

    public void setCustomMeasurements(JsonNode customMeasurements) {
        this.customMeasurements = customMeasurements;
    }

    public Boolean getIsSpecialOrder() {
        return isSpecialOrder;
    }

    public void setIsSpecialOrder(Boolean isSpecialOrder) {
        this.isSpecialOrder = isSpecialOrder;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public Integer getInStoreDiscountPercentage() {
        return inStoreDiscountPercentage;
    }

    public void setInStoreDiscountPercentage(Integer inStoreDiscountPercentage) {
        this.inStoreDiscountPercentage = inStoreDiscountPercentage;
    }

    public BigDecimal getInStoreDiscountAmount() {
        return inStoreDiscountAmount;
    }

    public void setInStoreDiscountAmount(BigDecimal inStoreDiscountAmount) {
        this.inStoreDiscountAmount = inStoreDiscountAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    // ── Helper Methods ────────────────────────────────────────────────────
    
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public void removeItem(OrderItem item) {
        items.remove(item);
        item.setOrder(null);
    }

    public boolean isGuest() {
        return user == null;
    }

    public boolean isStripeOrder() {
        return paymentProvider == PaymentProvider.STRIPE;
    }

    public boolean isPaid() {
        return paymentStatus == PaymentStatus.SUCCEEDED;
    }

    public boolean isCancelled() {
        return orderStatus == OrderStatus.CANCELLED;
    }
    
    public void appendAdminNote(String note) {
        String timestamp = LocalDateTime.now().toString();
        String newNote = String.format("[%s] %s", timestamp, note);
        
        if (this.adminNotes == null || this.adminNotes.trim().isEmpty()) {
            this.adminNotes = newNote;
        } else {
            this.adminNotes += "\n" + newNote;
        }
    }
}
