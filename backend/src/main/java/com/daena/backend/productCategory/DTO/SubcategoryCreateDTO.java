package com.daena.backend.productCategory.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class SubcategoryCreateDTO {
    
    @NotNull(message = "Category ID is required")
    private UUID categoryId;
    
    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;
    
    @NotBlank(message = "Slug is required")
    @Size(max = 255, message = "Slug must not exceed 255 characters")
    private String slug;
    
    private String description;
    
    @NotNull(message = "Display order is required")
    private Integer displayOrder;
    
    private Boolean isActive = true;
    
    private Boolean isAutoCollection = false;
    
    private String autoCollectionType;
    
    private String materialFilter;


    // Constructors
    public SubcategoryCreateDTO() {}

    // Getters and Setters
    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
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

}
