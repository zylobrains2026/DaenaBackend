package com.daena.backend.productCategory.DTO;


import java.time.LocalDateTime;
import java.util.UUID;

public class SubcategoryDTO {
    private UUID id;
    private UUID categoryId;
    private String categoryName;
    private String name;
    private String slug;
    private String description;
    private Integer displayOrder;
    private Boolean isActive;
    private Boolean isAutoCollection;
    private String autoCollectionType;
    private String materialFilter;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    // Constructors
    public SubcategoryDTO() {}

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Boolean getIsAutoCollection() {
        return isAutoCollection;
    }

    public void setIsAutoCollection(Boolean isAutoCollection) {
        this.isAutoCollection = isAutoCollection;
    }

    public String getAutoCollectionType() {
        return autoCollectionType;
    }

    public void setAutoCollectionType(String autoCollectionType) {
        this.autoCollectionType = autoCollectionType;
    }

    public String getMaterialFilter() {
        return materialFilter;
    }

    public void setMaterialFilter(String materialFilter) {
        this.materialFilter = materialFilter;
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

}
