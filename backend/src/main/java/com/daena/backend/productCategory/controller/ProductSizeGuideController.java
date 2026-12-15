package com.daena.backend.productCategory.controller;

import com.daena.backend.dto.ProductSizeGuideDTO;
import com.daena.backend.dto.UpsertProductSizeGuideRequest;
import com.daena.backend.productCategory.service.ProductSizeGuideService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Endpoints for managing size guides on individual products.
 *
 * GET    /api/admin/products/{productId}/size-guide       → get current size guide
 * PUT    /api/admin/products/{productId}/size-guide       → upsert (create or update)
 * PATCH  /api/admin/products/{productId}/size-guide/disable → set is_enabled = false
 * DELETE /api/admin/products/{productId}/size-guide       → delete the row entirely
 *
 * Public storefront:
 * GET    /api/products/{productId}/size-guide             → get if enabled
 */
@RestController
@CrossOrigin(origins = "http://localhost:3000")
public class ProductSizeGuideController {

    private final ProductSizeGuideService sizeGuideService;

    public ProductSizeGuideController(ProductSizeGuideService sizeGuideService) {
        this.sizeGuideService = sizeGuideService;
    }

    // ── Admin endpoints ───────────────────────────────────────────────────

    @GetMapping("/api/admin/products/{productId}/size-guide")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<ProductSizeGuideDTO> getProductSizeGuide(@PathVariable UUID productId) {
        return ResponseEntity.ok(sizeGuideService.getProductSizeGuide(productId));
    }

    @PutMapping("/api/admin/products/{productId}/size-guide")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<ProductSizeGuideDTO> upsertProductSizeGuide(
            @PathVariable UUID productId,
            @Valid @RequestBody UpsertProductSizeGuideRequest request) {
        return ResponseEntity.ok(sizeGuideService.upsertProductSizeGuide(productId, request));
    }

    @PatchMapping("/api/admin/products/{productId}/size-guide/disable")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<Void> disableProductSizeGuide(@PathVariable UUID productId) {
        sizeGuideService.disableProductSizeGuide(productId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/api/admin/products/{productId}/size-guide")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteProductSizeGuide(@PathVariable UUID productId) {
        sizeGuideService.deleteProductSizeGuide(productId);
        return ResponseEntity.noContent().build();
    }

    // ── Public storefront endpoint ────────────────────────────────────────

    @GetMapping("/api/products/{productId}/size-guide")
    public ResponseEntity<ProductSizeGuideDTO> getPublicSizeGuide(@PathVariable UUID productId) {
        try {
            ProductSizeGuideDTO guide = sizeGuideService.getProductSizeGuide(productId);
            // Only return if enabled
            if (Boolean.TRUE.equals(guide.getIsEnabled())) {
                return ResponseEntity.ok(guide);
            }
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.noContent().build();
        }
    }
}
