package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.ProductSizeGuide;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductSizeGuideRepository extends JpaRepository<ProductSizeGuide, UUID> {
    
    Optional<ProductSizeGuide> findByProductId(UUID productId);
    
    boolean existsByProductId(UUID productId);
    
    void deleteByProductId(UUID productId);
    
    // Count products using a specific template
    @Query("SELECT COUNT(psg) FROM ProductSizeGuide psg WHERE psg.template.id = :templateId")
    long countByTemplateId(UUID templateId);
}
