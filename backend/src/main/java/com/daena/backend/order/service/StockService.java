package com.daena.backend.order.service;

import com.daena.backend.tier.model.MembershipTier;

import java.util.List;
import java.util.UUID;

public interface StockService {

    /**
     * Phase 1 — soft check only. Does NOT deduct stock.
     * Returns true if the tier is allowed to purchase regardless of stock level.
     */
    boolean canPurchaseProduct(Integer stockQuantity, MembershipTier userTier);

    /**
     * Validate stock for all items before creating an order.
     * Returns a list of error messages; empty = all valid.
     */
    List<String> validateOrderStock(List<OrderStockCheck> items, MembershipTier userTier);

    /**
     * Phase 2 — Reserve stock atomically right after the order record is saved.
     * Deducts stock_quantity per variant and writes RESERVE ledger entries.
     * Idempotent: no-op if order.stockReserved == true.
     * Throws InsufficientStockException if any variant has insufficient stock.
     */
    void reserveStock(UUID orderId);

    /**
     * Phase 3 — Called when payment is confirmed (Stripe webhook or admin QR approval).
     * Stock is already deducted at reservation; this is now a no-op but left for
     * audit-note purposes and future hooks.
     */
    void deductStock(UUID orderId);

    /**
     * Phase 4 — Release stock back when an order is cancelled.
     * Reads RESERVE ledger entries and returns exactly those quantities.
     * Writes RELEASE ledger entries.
     * Idempotent: no-op if stockReserved==false OR stockReleased==true.
     */
    void releaseStock(UUID orderId);

    /**
     * Manual admin stock adjustment — sets variant to an absolute value.
     * Writes a ledger entry with the given reason and note.
     */
    int setVariantStock(UUID variantId, int newQty, String reason, String note, UUID actorId);

    /**
     * Whether any item in this order was out of stock at purchase time (special order).
     */
    boolean hasOutOfStockItems(UUID orderId);

    /**
     * DTO for stock validation checks.
     */
    record OrderStockCheck(
        UUID variantId,
        String productName,
        String variantDetails,
        Integer requestedQuantity,
        Integer availableStock
    ) {}
}
