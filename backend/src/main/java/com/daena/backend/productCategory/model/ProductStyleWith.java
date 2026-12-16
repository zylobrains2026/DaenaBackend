package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "product_style_with",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_style_with_product", columnNames = {"product_id"})
    },
    indexes = {
        @Index(name = "idx_product_style_with_product", columnList = "product_id"),
        @Index(name = "idx_product_style_with_styled", columnList = "styled_product_id")
    }
)
public class ProductStyleWith {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "styled_product_id", nullable = false)
    private Product styledProduct;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;


    // Constructors
    public ProductStyleWith() {}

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

    public Product getStyledProduct() {
        return styledProduct;
    }

    public void setStyledProduct(Product styledProduct) {
        this.styledProduct = styledProduct;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
