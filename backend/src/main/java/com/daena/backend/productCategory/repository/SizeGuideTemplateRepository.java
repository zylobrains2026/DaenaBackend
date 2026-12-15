package com.daena.backend.productCategory.repository;

import com.daena.backend.productCategory.model.SizeGuideTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SizeGuideTemplateRepository extends JpaRepository<SizeGuideTemplate, UUID> {
    Optional<SizeGuideTemplate> findByName(String name);
    boolean existsByName(String name);
}
