package com.daena.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class CreateSizeGuideTemplateRequest {

    @NotBlank(message = "Template name is required")
    private String name;

    private String description;

    @NotEmpty(message = "At least one size is required")
    private List<String> sizes;

    @NotEmpty(message = "At least one body part is required")
    private List<String> bodyParts;

    public CreateSizeGuideTemplateRequest() {}

    public CreateSizeGuideTemplateRequest(String name, String description, List<String> sizes, List<String> bodyParts) {
        this.name = name;
        this.description = description;
        this.sizes = sizes;
        this.bodyParts = bodyParts;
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

    public List<String> getSizes() {
        return sizes;
    }

    public void setSizes(List<String> sizes) {
        this.sizes = sizes;
    }

    public List<String> getBodyParts() {
        return bodyParts;
    }

    public void setBodyParts(List<String> bodyParts) {
        this.bodyParts = bodyParts;
    }
}
