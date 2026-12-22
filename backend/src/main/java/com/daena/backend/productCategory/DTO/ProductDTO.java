package com.daena.backend.productCategory.DTO;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ProductDTO {
    private UUID id;
    private String name;
    private String slug;
    private String description;
    private UUID subcategoryId;
    private String subcategoryName;
    private UUID categoryId;
    private String categoryName;
    private BigDecimal basePrice;
    private String material;
    private String careInstructions;
    private String fitNotes;
    private Integer weightGrams;
    private String metaTitle;
    private String metaDescription;
    private Boolean isActive;
    private Boolean isFeatured;
    private Boolean isBestSeller;
    private String earlyAccessTier;
    private LocalDateTime earlyAccessStartDate;
    private LocalDateTime earlyAccessEndDate;
    private Boolean isVipExclusive;
    private Boolean hasReservedInventory;
    private Integer reservedQuantity;
    private Integer publicQuantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ProductVariantDTO> variants;
    private List<ProductImageDTO> images;


    // Constructors
    public ProductDTO() {}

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

    public String getSubcategoryName() {
        return subcategoryName;
    }

    public void setSubcategoryName(String subcategoryName) {
        this.subcategoryName = subcategoryName;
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

    public List<ProductVariantDTO> getVariants() {
        return variants;
    }

    public void setVariants(List<ProductVariantDTO> variants) {
        this.variants = variants;
    }

    public List<ProductImageDTO> getImages() {
        return images;
    }

    public void setImages(List<ProductImageDTO> images) {
        this.images = images;
    }

}
