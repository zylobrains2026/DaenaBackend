package com.daena.backend.productCategory.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "product_size_guides",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_product_size_guide_product", columnNames = "product_id")
    },
    indexes = {
        @Index(name = "idx_product_size_guides_product", columnList = "product_id"),
        @Index(name = "idx_product_size_guides_template", columnList = "template_id"),
        @Index(name = "idx_product_size_guides_enabled", columnList = "is_enabled")
    }
)
public class ProductSizeGuide {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private SizeGuideTemplate template;

    @Column(name = "is_enabled", nullable = false)
    private Boolean isEnabled = false;

    // Store selected sizes as JSON array (subset of template sizes)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "selected_sizes", nullable = false, columnDefinition = "jsonb")
    private List<String> selectedSizes = new ArrayList<>();

    // Store selected body parts as JSON array (subset of template body parts)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "selected_body_parts", nullable = false, columnDefinition = "jsonb")
    private List<String> selectedBodyParts = new ArrayList<>();

    // Store measurements as JSON object
    // Structure: { "bodyPart": { "size": "value" } }
    // Example: { "Chest": { "S": "38", "M": "40", "L": "42" }, "Shoulder": { "S": "16.5", "M": "17" } }
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Map<String, String>> measurements = new HashMap<>();

    @Column(nullable = false, length = 10)
    private String unit = "inches";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Constructors
    public ProductSizeGuide() {}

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

    public SizeGuideTemplate getTemplate() {
        return template;
    }

    public void setTemplate(SizeGuideTemplate template) {
        this.template = template;
    }

    public Boolean getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Boolean isEnabled) {
        this.isEnabled = isEnabled;
    }

    public List<String> getSelectedSizes() {
        return selectedSizes;
    }

    public void setSelectedSizes(List<String> selectedSizes) {
        this.selectedSizes = selectedSizes != null ? new ArrayList<>(selectedSizes) : new ArrayList<>();
    }

    public List<String> getSelectedBodyParts() {
        return selectedBodyParts;
    }

    public void setSelectedBodyParts(List<String> selectedBodyParts) {
        this.selectedBodyParts = selectedBodyParts != null ? new ArrayList<>(selectedBodyParts) : new ArrayList<>();
    }

    public Map<String, Map<String, String>> getMeasurements() {
        return measurements;
    }

    public void setMeasurements(Map<String, Map<String, String>> measurements) {
        this.measurements = measurements != null ? new HashMap<>(measurements) : new HashMap<>();
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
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
