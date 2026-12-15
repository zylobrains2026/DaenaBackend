package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {

    List<ProductVariant> findByProductId(UUID productId);

    List<ProductVariant> findByProductIdAndIsAvailableTrue(UUID productId);

    Optional<ProductVariant> findByProductIdAndSizeAndColor(UUID productId, String size, String color);

    Optional<ProductVariant> findBySku(String sku);

    List<ProductVariant> findByStockQuantityLessThanEqual(Integer quantity);

    boolean existsBySku(String sku);

    boolean existsByProductIdAndSizeAndColor(UUID productId, String size, String color);
}
