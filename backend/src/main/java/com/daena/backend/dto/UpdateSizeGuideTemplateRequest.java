package com.daena.backend.dto;

public class UpdateSizeGuideTemplateRequest {
    // Only name and description can be updated (sizes and bodyParts are frozen)
    private String name;
    private String description;

    public UpdateSizeGuideTemplateRequest() {}

    public UpdateSizeGuideTemplateRequest(String name, String description) {
        this.name = name;
        this.description = description;
    }

    // Getters and Setters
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
}
