package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_products_slug", columnList = "slug"),
    @Index(name = "idx_products_subcategory", columnList = "subcategory_id"),
    @Index(name = "idx_products_category", columnList = "category_id"),
    @Index(name = "idx_products_active", columnList = "is_active"),
    @Index(name = "idx_products_featured", columnList = "is_featured"),
    @Index(name = "idx_products_material", columnList = "material"),
    @Index(name = "idx_products_created_at", columnList = "created_at"),
    @Index(name = "idx_products_price", columnList = "base_price"),
    @Index(name = "idx_products_early_access_tier", columnList = "early_access_tier"),
    @Index(name = "idx_products_vip_exclusive", columnList = "is_vip_exclusive")
})
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 500)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategory_id")
    private Subcategory subcategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    // Pricing
    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    // Product Details
    @Column(nullable = false, columnDefinition = "TEXT")
    private String material;

    @Column(name = "care_instructions", columnDefinition = "TEXT")
    private String careInstructions;

    @Column(name = "fit_notes", columnDefinition = "TEXT")
    private String fitNotes;

    // Shipping
    @Column(name = "weight_grams")
    private Integer weightGrams;

    // SEO
    @Column(name = "meta_title")
    private String metaTitle;

    @Column(name = "meta_description", columnDefinition = "TEXT")
    private String metaDescription;

    // Flags
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "is_featured", nullable = false)
    private Boolean isFeatured = false;

    @Column(name = "is_best_seller", nullable = false)
    private Boolean isBestSeller = false;

    // Size Variants flag
    @Column(name = "has_sizes", nullable = false)
    private Boolean hasSizes = true;

    // Early Access / VIP
    @Column(name = "early_access_tier", length = 20)
    @Enumerated(EnumType.STRING)
    private EarlyAccessTier earlyAccessTier = EarlyAccessTier.PUBLIC;

    @Column(name = "early_access_start_date")
    private LocalDateTime earlyAccessStartDate;

    @Column(name = "early_access_end_date")
    private LocalDateTime earlyAccessEndDate;

    @Column(name = "is_vip_exclusive", nullable = false)
    private Boolean isVipExclusive = false;

    @Column(name = "has_reserved_inventory", nullable = false)
    private Boolean hasReservedInventory = false;

    @Column(name = "reserved_quantity", nullable = false)
    private Integer reservedQuantity = 0;

    @Column(name = "public_quantity")
    private Integer publicQuantity;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Relationships
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ProductVariant> variants = new LinkedHashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ProductImage> images = new LinkedHashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductCollection> productCollections = new ArrayList<>();

    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private ProductStyleWith styleWith;

    public enum EarlyAccessTier {
        VIP,
        PREMIUM,
        LOYAL,
        PUBLIC
    }


    // Constructors
    public Product() {}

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

    public Subcategory getSubcategory() {
        return subcategory;
    }

    public void setSubcategory(Subcategory subcategory) {
        this.subcategory = subcategory;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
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

    public Boolean getHasSizes() { return hasSizes; }
    public void setHasSizes(Boolean hasSizes) { this.hasSizes = hasSizes; }

    public EarlyAccessTier getEarlyAccessTier() {
        return earlyAccessTier;
    }

    public void setEarlyAccessTier(EarlyAccessTier earlyAccessTier) {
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

    public Set<ProductVariant> getVariants() {
        return variants;
    }

    public void setVariants(Set<ProductVariant> variants) {
        this.variants = variants;
    }

    public Set<ProductImage> getImages() {
        return images;
    }

    public void setImages(Set<ProductImage> images) {
        this.images = images;
    }

    public List<ProductCollection> getProductCollections() {
        return productCollections;
    }

    public void setProductCollections(List<ProductCollection> productCollections) {
        this.productCollections = productCollections;
    }

    public ProductStyleWith getStyleWith() {
        return styleWith;
    }

    public void setStyleWith(ProductStyleWith styleWith) {
        this.styleWith = styleWith;
    }

}
