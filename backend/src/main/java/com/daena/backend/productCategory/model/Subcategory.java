package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "subcategories", 
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_subcategory_category_slug", columnNames = {"category_id", "slug"})
    },
    indexes = {
        @Index(name = "idx_subcategories_category", columnList = "category_id"),
        @Index(name = "idx_subcategories_slug", columnList = "slug"),
        @Index(name = "idx_subcategories_active", columnList = "is_active"),
        @Index(name = "idx_subcategories_auto_collection", columnList = "is_auto_collection")
    }
)
public class Subcategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 255)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    // Auto-Collection Fields
    @Column(name = "is_auto_collection", nullable = false)
    private Boolean isAutoCollection = false;

    @Column(name = "auto_collection_type", length = 50)
    @Enumerated(EnumType.STRING)
    private AutoCollectionType autoCollectionType;

    @Column(name = "material_filter")
    private String materialFilter;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "subcategory")
    private List<Product> products = new ArrayList<>();

    @OneToMany(mappedBy = "collection")
    private List<ProductCollection> productCollections = new ArrayList<>();

    public enum AutoCollectionType {
        NEW_ARRIVALS,
        BEST_SELLERS,
        MATERIAL_BASED
    }


    // Constructors
    public Subcategory() {}

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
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

    public AutoCollectionType getAutoCollectionType() {
        return autoCollectionType;
    }

    public void setAutoCollectionType(AutoCollectionType autoCollectionType) {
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

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }

    public List<ProductCollection> getProductCollections() {
        return productCollections;
    }

    public void setProductCollections(List<ProductCollection> productCollections) {
        this.productCollections = productCollections;
    }

}
