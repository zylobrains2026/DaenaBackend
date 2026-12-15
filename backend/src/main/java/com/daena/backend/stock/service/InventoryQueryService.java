package com.daena.backend.stock.service;

import com.daena.backend.stock.dto.InventoryMovementResponse;
import com.daena.backend.stock.dto.StockAdjustmentRequest;
import com.daena.backend.stock.dto.StockAdjustmentResponse;
import com.daena.backend.stock.dto.StockSummaryResponse;

import java.util.List;
import java.util.UUID;

/**
 * Admin-facing read + manual adjustment operations for stock and the ledger.
 */
public interface InventoryQueryService {

    /** Full ledger history for a variant, newest first */
    List<InventoryMovementResponse> getVariantHistory(UUID variantId);

    /** Ledger entries for an order (reserve + release) */
    List<InventoryMovementResponse> getOrderMovements(UUID orderId);

    /** Stock summary (per variant) for a product */
    StockSummaryResponse getProductStockSummary(UUID productId);

    /** Manual adjustment via setVariantStock */
    StockAdjustmentResponse adjustVariantStock(UUID variantId, StockAdjustmentRequest request, UUID actorId);
}
