package com.daena.backend.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SizeGuideTemplateDTO {
    private UUID id;
    private String name;
    private String description;
    private List<String> sizes = new ArrayList<>();
    private List<String> bodyParts = new ArrayList<>();
    private Boolean isFrozen = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // For list view - shows how many products use this template
    private Long productCount;

    public SizeGuideTemplateDTO() {}

    public SizeGuideTemplateDTO(UUID id, String name, String description, 
                                List<String> sizes, List<String> bodyParts, 
                                Boolean isFrozen, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sizes = sizes != null ? new ArrayList<>(sizes) : new ArrayList<>();
        this.bodyParts = bodyParts != null ? new ArrayList<>(bodyParts) : new ArrayList<>();
        this.isFrozen = isFrozen;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getSizes() {
        return sizes;
    }

    public void setSizes(List<String> sizes) {
        this.sizes = sizes != null ? new ArrayList<>(sizes) : new ArrayList<>();
    }

    public List<String> getBodyParts() {
        return bodyParts;
    }

    public void setBodyParts(List<String> bodyParts) {
        this.bodyParts = bodyParts != null ? new ArrayList<>(bodyParts) : new ArrayList<>();
    }

    public Boolean getIsFrozen() {
        return isFrozen;
    }

    public void setIsFrozen(Boolean isFrozen) {
        this.isFrozen = isFrozen;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getProductCount() {
        return productCount;
    }

    public void setProductCount(Long productCount) {
        this.productCount = productCount;
    }
}
