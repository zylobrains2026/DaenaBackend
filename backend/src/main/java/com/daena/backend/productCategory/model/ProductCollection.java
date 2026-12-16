package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "product_collections",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_product_collection", columnNames = {"product_id", "collection_id"})
    },
    indexes = {
        @Index(name = "idx_product_collections_product", columnList = "product_id"),
        @Index(name = "idx_product_collections_collection", columnList = "collection_id"),
        @Index(name = "idx_product_collections_manual", columnList = "manually_added")
    }
)
public class ProductCollection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id", nullable = false)
    private Subcategory collection;

    @Column(name = "manually_added", nullable = false)
    private Boolean manuallyAdded = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;


    // Constructors
    public ProductCollection() {}

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Subcategory getCollection() {
        return collection;
    }

    public void setCollection(Subcategory collection) {
        this.collection = collection;
    }

    public Boolean getManuallyAdded() {
        return manuallyAdded;
    }

    public void setManuallyAdded(Boolean manuallyAdded) {
        this.manuallyAdded = manuallyAdded;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
