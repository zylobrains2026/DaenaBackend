package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.Subcategory;
import com.daena.backend.productCategory.model.Subcategory.AutoCollectionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubcategoryRepository extends JpaRepository<Subcategory, UUID> {
    
    Optional<Subcategory> findBySlug(String slug);
    
    Optional<Subcategory> findByCategoryIdAndSlug(UUID categoryId, String slug);
    
    List<Subcategory> findByCategoryIdAndIsActiveTrueOrderByDisplayOrderAsc(UUID categoryId);
    
    List<Subcategory> findByCategoryIdOrderByDisplayOrderAsc(UUID categoryId);
    
    List<Subcategory> findByIsAutoCollectionTrue();
    
    List<Subcategory> findByAutoCollectionType(AutoCollectionType type);
    
    boolean existsByCategoryIdAndSlug(UUID categoryId, String slug);
    
    boolean existsBySlug(String slug);
}
