package com.daena.backend.currency.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "currencies", indexes = {
    @Index(name = "idx_currency_code", columnList = "code", unique = true)
})
public class Currency {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 3)
    private String code; // ISO 4217 (USD, EUR, NPR, etc.)

    @Column(nullable = false, length = 100)
    private String name; // "US Dollar", "Nepalese Rupee"

    @Column(nullable = false, length = 10)
    private String symbol; // "$", "Rs.", "€"

    @Column(name = "is_base_currency", nullable = false)
    private Boolean isBaseCurrency = false; // Only NPR should be true

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "is_stripe_supported", nullable = false)
    private Boolean isStripeSupported = false;

    @Column(name = "is_zero_decimal", nullable = false)
    private Boolean isZeroDecimal = false; // JPY, KRW have no cents

    @Column(name = "decimal_places", nullable = false)
    private Integer decimalPlaces = 2;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Constructors
    public Currency() {
    }

    public Currency(UUID id, String code, String name, String symbol, Boolean isBaseCurrency, 
                   Boolean isActive, Boolean isStripeSupported, Boolean isZeroDecimal, 
                   Integer decimalPlaces, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.symbol = symbol;
        this.isBaseCurrency = isBaseCurrency;
        this.isActive = isActive;
        this.isStripeSupported = isStripeSupported;
        this.isZeroDecimal = isZeroDecimal;
        this.decimalPlaces = decimalPlaces;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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
}
