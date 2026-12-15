package com.daena.backend.dto;

import java.time.LocalDateTime;
import java.util.*;

public class ProductSizeGuideDTO {
    private UUID id;
    private UUID productId;
    private UUID templateId;
    private Boolean isEnabled = false;
    private List<String> selectedSizes = new ArrayList<>();
    private List<String> selectedBodyParts = new ArrayList<>();
    private Map<String, Map<String, String>> measurements = new HashMap<>();
    private String unit = "inches";
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Nested template details (for client convenience)
    private SizeGuideTemplateDTO template;

    public ProductSizeGuideDTO() {}

    public ProductSizeGuideDTO(UUID id, UUID productId, UUID templateId, 
                               Boolean isEnabled, List<String> selectedSizes, 
                               List<String> selectedBodyParts, 
                               Map<String, Map<String, String>> measurements, 
                               String unit, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.productId = productId;
        this.templateId = templateId;
        this.isEnabled = isEnabled;
        this.selectedSizes = selectedSizes != null ? new ArrayList<>(selectedSizes) : new ArrayList<>();
        this.selectedBodyParts = selectedBodyParts != null ? new ArrayList<>(selectedBodyParts) : new ArrayList<>();
        this.measurements = measurements != null ? new HashMap<>(measurements) : new HashMap<>();
        this.unit = unit;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public void setTemplateId(UUID templateId) {
        this.templateId = templateId;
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

    public SizeGuideTemplateDTO getTemplate() {
        return template;
    }

    public void setTemplate(SizeGuideTemplateDTO template) {
        this.template = template;
    }
}
