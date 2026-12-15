package com.daena.backend.productCategory.service;

import com.daena.backend.productCategory.DTO.ProductVariantCreateDTO;
import com.daena.backend.productCategory.DTO.ProductVariantDTO;

import java.util.List;
import java.util.UUID;

public interface ProductVariantService {
    
    ProductVariantDTO createVariant(ProductVariantCreateDTO variantCreateDTO);
    
    ProductVariantDTO updateVariant(UUID id, ProductVariantCreateDTO variantCreateDTO);
    
    ProductVariantDTO getVariantById(UUID id);
    
    List<ProductVariantDTO> getVariantsByProduct(UUID productId);
    
    List<ProductVariantDTO> getAvailableVariantsByProduct(UUID productId);
    
    void deleteVariant(UUID id);
    
    void updateStock(UUID variantId, Integer quantity);
}
