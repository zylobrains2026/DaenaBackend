package com.daena.backend.stock.dto;

import com.daena.backend.stock.model.InventoryMovement.MovementReason;

import java.time.LocalDateTime;

/**
 * Read-only response returned to the admin when querying inventory history.
 */
public class InventoryMovementResponse {

    private Long id;
    private String variantId;
    private String variantDetails;   // e.g. "Navy / M"
    private String productName;
    private Integer delta;
    private MovementReason reason;
    private String orderId;
    private String orderNumber;
    private String actorId;
    private String note;
    private Integer stockAfter;
    private LocalDateTime createdAt;

    public InventoryMovementResponse() {}

    // ── Getters & Setters ─────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getVariantId() { return variantId; }
    public void setVariantId(String variantId) { this.variantId = variantId; }

    public String getVariantDetails() { return variantDetails; }
    public void setVariantDetails(String variantDetails) { this.variantDetails = variantDetails; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public Integer getDelta() { return delta; }
    public void setDelta(Integer delta) { this.delta = delta; }

    public MovementReason getReason() { return reason; }
    public void setReason(MovementReason reason) { this.reason = reason; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Integer getStockAfter() { return stockAfter; }
    public void setStockAfter(Integer stockAfter) { this.stockAfter = stockAfter; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
