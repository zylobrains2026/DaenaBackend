package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "size_guide_templates",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_template_name", columnNames = "name")
    },
    indexes = {
        @Index(name = "idx_size_guide_templates_frozen", columnList = "is_frozen")
    }
)
public class SizeGuideTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    // Store sizes as JSON array e.g. ["XS","S","M","L","XL","XXL"]
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> sizes = new ArrayList<>();

    // Store body parts as JSON array e.g. ["Length","Chest","Shoulder","Sleeve Length"]
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "body_parts", nullable = false, columnDefinition = "jsonb")
    private List<String> bodyParts = new ArrayList<>();

    @Column(name = "is_frozen", nullable = false)
    private Boolean isFrozen = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Constructors
    public SizeGuideTemplate() {}

    public SizeGuideTemplate(String name, String description, List<String> sizes, List<String> bodyParts) {
        this.name = name;
        this.description = description;
        this.sizes = sizes != null ? new ArrayList<>(sizes) : new ArrayList<>();
        this.bodyParts = bodyParts != null ? new ArrayList<>(bodyParts) : new ArrayList<>();
        this.isFrozen = true;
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
}
