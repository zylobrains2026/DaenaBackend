package com.daena.backend.productCategory.service;

import com.daena.backend.productCategory.DTO.ProductImageCreateDTO;
import com.daena.backend.productCategory.DTO.ProductImageDTO;

import java.util.List;
import java.util.UUID;

public interface ProductImageService {
    
    ProductImageDTO addImage(ProductImageCreateDTO imageCreateDTO);
    
    ProductImageDTO getImageById(UUID id);
    
    List<ProductImageDTO> getImagesByProduct(UUID productId);
    
    ProductImageDTO getPrimaryImage(UUID productId);
    
    void deleteImage(UUID id);
    
    void setPrimaryImage(UUID imageId);
}
