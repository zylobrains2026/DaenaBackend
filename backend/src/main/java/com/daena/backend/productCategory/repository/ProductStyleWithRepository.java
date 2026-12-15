package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.ProductStyleWith;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductStyleWithRepository extends JpaRepository<ProductStyleWith, UUID> {
    
    Optional<ProductStyleWith> findByProductId(UUID productId);
    
    boolean existsByProductId(UUID productId);
    
    void deleteByProductId(UUID productId);
}
