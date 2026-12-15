package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.Product.EarlyAccessTier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    
    Optional<Product> findBySlug(String slug);
    
    Page<Product> findBySubcategoryIdAndIsActiveTrue(UUID subcategoryId, Pageable pageable);
    
    Page<Product> findByIsActiveTrueOrderByCreatedAtDesc(Pageable pageable);
    
    Page<Product> findByIsFeaturedTrueAndIsActiveTrue(Pageable pageable);
    
    Page<Product> findByIsBestSellerTrueAndIsActiveTrue(Pageable pageable);
    
    // Material-based search
    Page<Product> findByMaterialContainingIgnoreCaseAndIsActiveTrue(String material, Pageable pageable);
    
    // Early access
    List<Product> findByEarlyAccessTierAndIsActiveTrue(EarlyAccessTier tier);
    
    List<Product> findByIsVipExclusiveTrueAndIsActiveTrue();
    
    // New arrivals (created in last 30 days)
    @Query("SELECT p FROM Product p WHERE p.createdAt >= :since AND p.isActive = true ORDER BY p.createdAt DESC")
    List<Product> findNewArrivals(@Param("since") LocalDateTime since);

    // New arrivals — pageable (all time, newest first)
    @Query("SELECT p FROM Product p WHERE p.isActive = true ORDER BY p.createdAt DESC")
    Page<Product> findNewArrivalsPageable(Pageable pageable);
    
    // Full-text search
    @Query("SELECT p FROM Product p WHERE " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.material) LIKE LOWER(CONCAT('%', :query, '%'))) AND " +
           "p.isActive = true")
    Page<Product> searchProducts(@Param("query") String query, Pageable pageable);
    
    boolean existsBySlug(String slug);
    
    long countBySubcategoryId(UUID subcategoryId);
}
