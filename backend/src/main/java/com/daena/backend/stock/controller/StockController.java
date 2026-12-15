package com.daena.backend.stock.controller;

import com.daena.backend.security.SecurityUtils;
import com.daena.backend.stock.dto.InventoryMovementResponse;
import com.daena.backend.stock.dto.StockAdjustmentRequest;
import com.daena.backend.stock.dto.StockAdjustmentResponse;
import com.daena.backend.stock.dto.StockSummaryResponse;
import com.daena.backend.stock.service.InventoryQueryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/stock")
@PreAuthorize("hasRole('ADMIN')")
public class StockController {

    private final InventoryQueryService inventoryQueryService;
    private final SecurityUtils securityUtils;

    public StockController(InventoryQueryService inventoryQueryService, SecurityUtils securityUtils) {
        this.inventoryQueryService = inventoryQueryService;
        this.securityUtils = securityUtils;
    }

    /** GET /api/admin/stock/variant/{variantId}/history */
    @GetMapping("/variant/{variantId}/history")
    public ResponseEntity<List<InventoryMovementResponse>> getVariantHistory(@PathVariable UUID variantId) {
        return ResponseEntity.ok(inventoryQueryService.getVariantHistory(variantId));
    }

    /** GET /api/admin/stock/order/{orderId}/movements */
    @GetMapping("/order/{orderId}/movements")
    public ResponseEntity<List<InventoryMovementResponse>> getOrderMovements(@PathVariable UUID orderId) {
        return ResponseEntity.ok(inventoryQueryService.getOrderMovements(orderId));
    }

    /** GET /api/admin/stock/product/{productId}/summary */
    @GetMapping("/product/{productId}/summary")
    public ResponseEntity<StockSummaryResponse> getProductStockSummary(@PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryQueryService.getProductStockSummary(productId));
    }

    /** PATCH /api/admin/stock/variant/{variantId} */
    @PatchMapping("/variant/{variantId}")
    public ResponseEntity<?> adjustStock(
            @PathVariable UUID variantId,
            @Valid @RequestBody StockAdjustmentRequest request,
            Authentication auth) {
        try {
            UUID actorId = securityUtils.resolveUserId(auth);
            StockAdjustmentResponse resp = inventoryQueryService.adjustVariantStock(variantId, request, actorId);
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }
}
