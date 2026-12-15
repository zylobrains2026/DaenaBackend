package com.daena.backend.productCategory.controller;

import com.daena.backend.productCategory.DTO.ProductVariantCreateDTO;
import com.daena.backend.productCategory.DTO.ProductVariantDTO;
import com.daena.backend.productCategory.service.ProductVariantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/product-variants")
@CrossOrigin(origins = "http://localhost:3000")
public class ProductVariantController {

    private final ProductVariantService variantService;

    public ProductVariantController(ProductVariantService variantService) {
        this.variantService = variantService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<ProductVariantDTO> createVariant(@Valid @RequestBody ProductVariantCreateDTO variantCreateDTO) {
        ProductVariantDTO created = variantService.createVariant(variantCreateDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<ProductVariantDTO> updateVariant(
            @PathVariable UUID id,
            @Valid @RequestBody ProductVariantCreateDTO variantCreateDTO) {
        ProductVariantDTO updated = variantService.updateVariant(id, variantCreateDTO);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductVariantDTO> getVariantById(@PathVariable UUID id) {
        ProductVariantDTO variant = variantService.getVariantById(id);
        return ResponseEntity.ok(variant);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductVariantDTO>> getVariantsByProduct(@PathVariable UUID productId) {
        List<ProductVariantDTO> variants = variantService.getVariantsByProduct(productId);
        return ResponseEntity.ok(variants);
    }

    @GetMapping("/product/{productId}/available")
    public ResponseEntity<List<ProductVariantDTO>> getAvailableVariantsByProduct(@PathVariable UUID productId) {
        List<ProductVariantDTO> variants = variantService.getAvailableVariantsByProduct(productId);
        return ResponseEntity.ok(variants);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteVariant(@PathVariable UUID id) {
        variantService.deleteVariant(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<Void> updateStock(
            @PathVariable UUID id,
            @RequestParam Integer quantity) {
        variantService.updateStock(id, quantity);
        return ResponseEntity.ok().build();
    }
}
