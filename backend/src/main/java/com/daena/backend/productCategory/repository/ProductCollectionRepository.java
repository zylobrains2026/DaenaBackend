package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.ProductCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductCollectionRepository extends JpaRepository<ProductCollection, UUID> {
    
    List<ProductCollection> findByProductId(UUID productId);
    
    List<ProductCollection> findByCollectionId(UUID collectionId);
    
    List<ProductCollection> findByCollectionIdAndManuallyAddedFalse(UUID collectionId);
    
    boolean existsByProductIdAndCollectionId(UUID productId, UUID collectionId);
    
    @Modifying
    @Query("DELETE FROM ProductCollection pc WHERE pc.collection.id = :collectionId AND pc.manuallyAdded = false")
    void deleteAutoPopulatedByCollectionId(@Param("collectionId") UUID collectionId);
}
