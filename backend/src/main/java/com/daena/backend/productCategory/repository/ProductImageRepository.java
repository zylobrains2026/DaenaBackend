package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, UUID> {
    
    List<ProductImage> findByProductIdOrderByDisplayOrderAsc(UUID productId);
    
    Optional<ProductImage> findByProductIdAndIsPrimaryTrue(UUID productId);
    
    List<ProductImage> findByProductIdAndColorName(UUID productId, String colorName);
    
    boolean existsByProductIdAndDisplayOrder(UUID productId, Integer displayOrder);
    
    long countByProductId(UUID productId);
}
