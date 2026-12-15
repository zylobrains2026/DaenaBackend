package com.daena.backend.wishlist.dto;

import java.util.UUID;

public class AddToWishlistRequest {
    private UUID productId;
    private UUID variantId;
    private Integer quantity;
    private String customMeasurements;

    // Constructors
    public AddToWishlistRequest() {
    }

    // Getters and Setters
    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public UUID getVariantId() {
        return variantId;
    }

    public void setVariantId(UUID variantId) {
        this.variantId = variantId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getCustomMeasurements() {
        return customMeasurements;
    }

    public void setCustomMeasurements(String customMeasurements) {
        this.customMeasurements = customMeasurements;
    }
}
