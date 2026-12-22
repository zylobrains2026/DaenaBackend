package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.Product.EarlyAccessTier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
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
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Optional<Product> findById(UUID id);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Optional<Product> findBySlug(String slug);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findBySubcategoryIdAndIsActiveTrue(UUID subcategoryId, Pageable pageable);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findByCategoryIdAndIsActiveTrue(UUID categoryId, Pageable pageable);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findByIsActiveTrueOrderByCreatedAtDesc(Pageable pageable);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findByIsFeaturedTrueAndIsActiveTrue(Pageable pageable);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findByIsBestSellerTrueAndIsActiveTrue(Pageable pageable);
    
    // Material-based search
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    Page<Product> findByMaterialContainingIgnoreCaseAndIsActiveTrue(String material, Pageable pageable);
    
    // Early access
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    List<Product> findByEarlyAccessTierAndIsActiveTrue(EarlyAccessTier tier);
    
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    List<Product> findByIsVipExclusiveTrueAndIsActiveTrue();
    
    // New arrivals (created in last 30 days)
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    @Query("SELECT p FROM Product p WHERE p.createdAt >= :since AND p.isActive = true ORDER BY p.createdAt DESC")
    List<Product> findNewArrivals(@Param("since") LocalDateTime since);

    // New arrivals — pageable (all time, newest first)
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    @Query("SELECT p FROM Product p WHERE p.isActive = true ORDER BY p.createdAt DESC")
    Page<Product> findNewArrivalsPageable(Pageable pageable);
    
    // Full-text search
    @EntityGraph(attributePaths = {"subcategory", "subcategory.category", "category", "variants", "images"})
    @Query("SELECT p FROM Product p WHERE " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.material) LIKE LOWER(CONCAT('%', :query, '%'))) AND " +
           "p.isActive = true")
    Page<Product> searchProducts(@Param("query") String query, Pageable pageable);
    
    boolean existsBySlug(String slug);
    
    long countBySubcategoryId(UUID subcategoryId);
}
