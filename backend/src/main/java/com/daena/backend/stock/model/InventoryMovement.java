package com.daena.backend.stock.model;

import com.daena.backend.order.model.Order;
import com.daena.backend.productCategory.model.ProductVariant;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Append-only ledger of every stock change.
 * No rows are ever updated or deleted.
 */
@Entity
@Table(
    name = "inventory_movements",
    indexes = {
        @Index(name = "idx_inv_variant",    columnList = "variant_id"),
        @Index(name = "idx_inv_order",      columnList = "order_id"),
        @Index(name = "idx_inv_reason",     columnList = "reason"),
        @Index(name = "idx_inv_created_at", columnList = "created_at")
    }
)
public class InventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    /** Positive = stock added, negative = stock removed */
    @Column(nullable = false)
    private Integer delta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MovementReason reason;

    /** Nullable — manual adjustments have no order */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    /** UUID of the admin or system that made the change */
    @Column(name = "actor")
    private UUID actor;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    /** Snapshot of stock_quantity AFTER this movement */
    @Column(name = "stock_after", nullable = false)
    private Integer stockAfter;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum MovementReason {
        RESERVE,
        RELEASE,
        ADJUSTMENT,
        POS_SALE,
        RESTOCK,
        AUDIT_RESET
    }

    public InventoryMovement() {}

    // ── Getters & Setters ─────────────────────────────────────────────────

    public Long getId() { return id; }

    public ProductVariant getVariant() { return variant; }
    public void setVariant(ProductVariant variant) { this.variant = variant; }

    public Integer getDelta() { return delta; }
    public void setDelta(Integer delta) { this.delta = delta; }

    public MovementReason getReason() { return reason; }
    public void setReason(MovementReason reason) { this.reason = reason; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public UUID getActor() { return actor; }
    public void setActor(UUID actor) { this.actor = actor; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Integer getStockAfter() { return stockAfter; }
    public void setStockAfter(Integer stockAfter) { this.stockAfter = stockAfter; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}
