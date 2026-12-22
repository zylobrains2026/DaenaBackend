package com.daena.backend.productCategory.DTO;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class ProductCreateDTO {
    
    @NotBlank(message = "Name is required")
    @Size(max = 500, message = "Name must not exceed 500 characters")
    private String name;
    
    @NotBlank(message = "Slug is required")
    @Size(max = 255, message = "Slug must not exceed 255 characters")
    private String slug;
    
    @NotBlank(message = "Description is required")
    @Size(min = 50, message = "Description should be at least 50 characters")
    private String description;
    
    private UUID subcategoryId;

    private UUID categoryId;
    
    @NotNull(message = "Base price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Base price must be >= 0")
    private BigDecimal basePrice;
    
    @NotBlank(message = "Material is required")
    private String material;
    
    private String careInstructions;
    
    private String fitNotes;
    
    private Integer weightGrams;
    
    private String metaTitle;
    
    private String metaDescription;
    
    private Boolean isActive = true;
    
    private Boolean isFeatured = false;
    
    private Boolean isBestSeller = false;
    
    private String earlyAccessTier = "PUBLIC";
    
    private LocalDateTime earlyAccessStartDate;
    
    private LocalDateTime earlyAccessEndDate;
    
    private Boolean isVipExclusive = false;
    
    private Boolean hasReservedInventory = false;
    
    private Integer reservedQuantity = 0;
    
    private Integer publicQuantity;


    // Constructors
    public ProductCreateDTO() {}

    // Getters and Setters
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

    public UUID getSubcategoryId() {
        return subcategoryId;
    }

    public void setSubcategoryId(UUID subcategoryId) {
        this.subcategoryId = subcategoryId;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public String getCareInstructions() {
        return careInstructions;
    }

    public void setCareInstructions(String careInstructions) {
        this.careInstructions = careInstructions;
    }

    public String getFitNotes() {
        return fitNotes;
    }

    public void setFitNotes(String fitNotes) {
        this.fitNotes = fitNotes;
    }

    public Integer getWeightGrams() {
        return weightGrams;
    }

    public void setWeightGrams(Integer weightGrams) {
        this.weightGrams = weightGrams;
    }

    public String getMetaTitle() {
        return metaTitle;
    }

    public void setMetaTitle(String metaTitle) {
        this.metaTitle = metaTitle;
    }

    public String getMetaDescription() {
        return metaDescription;
    }

    public void setMetaDescription(String metaDescription) {
        this.metaDescription = metaDescription;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Boolean getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(Boolean isFeatured) {
        this.isFeatured = isFeatured;
    }

    public Boolean getIsBestSeller() {
        return isBestSeller;
    }

    public void setIsBestSeller(Boolean isBestSeller) {
        this.isBestSeller = isBestSeller;
    }

    public String getEarlyAccessTier() {
        return earlyAccessTier;
    }

    public void setEarlyAccessTier(String earlyAccessTier) {
        this.earlyAccessTier = earlyAccessTier;
    }

    public LocalDateTime getEarlyAccessStartDate() {
        return earlyAccessStartDate;
    }

    public void setEarlyAccessStartDate(LocalDateTime earlyAccessStartDate) {
        this.earlyAccessStartDate = earlyAccessStartDate;
    }

    public LocalDateTime getEarlyAccessEndDate() {
        return earlyAccessEndDate;
    }

    public void setEarlyAccessEndDate(LocalDateTime earlyAccessEndDate) {
        this.earlyAccessEndDate = earlyAccessEndDate;
    }

    public Boolean getIsVipExclusive() {
        return isVipExclusive;
    }

    public void setIsVipExclusive(Boolean isVipExclusive) {
        this.isVipExclusive = isVipExclusive;
    }

    public Boolean getHasReservedInventory() {
        return hasReservedInventory;
    }

    public void setHasReservedInventory(Boolean hasReservedInventory) {
        this.hasReservedInventory = hasReservedInventory;
    }

    public Integer getReservedQuantity() {
        return reservedQuantity;
    }

    public void setReservedQuantity(Integer reservedQuantity) {
        this.reservedQuantity = reservedQuantity;
    }

    public Integer getPublicQuantity() {
        return publicQuantity;
    }

    public void setPublicQuantity(Integer publicQuantity) {
        this.publicQuantity = publicQuantity;
    }

}
