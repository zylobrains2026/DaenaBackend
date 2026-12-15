package com.daena.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class UpsertProductSizeGuideRequest {

    @NotNull(message = "Template ID is required")
    private UUID templateId;

    private Boolean isEnabled = false;

    private List<String> selectedSizes;

    private List<String> selectedBodyParts;

    private Map<String, Map<String, String>> measurements;

    private String unit = "inches";

    public UpsertProductSizeGuideRequest() {}

    // Getters and Setters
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
        this.selectedSizes = selectedSizes;
    }

    public List<String> getSelectedBodyParts() {
        return selectedBodyParts;
    }

    public void setSelectedBodyParts(List<String> selectedBodyParts) {
        this.selectedBodyParts = selectedBodyParts;
    }

    public Map<String, Map<String, String>> getMeasurements() {
        return measurements;
    }

    public void setMeasurements(Map<String, Map<String, String>> measurements) {
        this.measurements = measurements;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }
}
