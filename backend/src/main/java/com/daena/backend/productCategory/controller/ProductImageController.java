package com.daena.backend.productCategory.controller;

import com.daena.backend.productCategory.DTO.ProductImageCreateDTO;
import com.daena.backend.productCategory.DTO.ProductImageDTO;
import com.daena.backend.productCategory.service.ProductImageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/product-images")
@CrossOrigin(origins = "http://localhost:3000")
public class ProductImageController {

    private final ProductImageService imageService;

    public ProductImageController(ProductImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<ProductImageDTO> addImage(@Valid @RequestBody ProductImageCreateDTO imageCreateDTO) {
        ProductImageDTO created = imageService.addImage(imageCreateDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductImageDTO> getImageById(@PathVariable UUID id) {
        ProductImageDTO image = imageService.getImageById(id);
        return ResponseEntity.ok(image);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductImageDTO>> getImagesByProduct(@PathVariable UUID productId) {
        List<ProductImageDTO> images = imageService.getImagesByProduct(productId);
        return ResponseEntity.ok(images);
    }

    @GetMapping("/product/{productId}/primary")
    public ResponseEntity<ProductImageDTO> getPrimaryImage(@PathVariable UUID productId) {
        ProductImageDTO image = imageService.getPrimaryImage(productId);
        return ResponseEntity.ok(image);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<Void> deleteImage(@PathVariable UUID id) {
        imageService.deleteImage(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/set-primary")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'SELLER')")
    public ResponseEntity<Void> setPrimaryImage(@PathVariable UUID id) {
        imageService.setPrimaryImage(id);
        return ResponseEntity.ok().build();
    }
}
