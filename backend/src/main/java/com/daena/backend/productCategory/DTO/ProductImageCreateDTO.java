package com.daena.backend.productCategory.DTO;

import jakarta.validation.constraints.*;

import java.util.UUID;

public class ProductImageCreateDTO {
    
    @NotNull(message = "Product ID is required")
    private UUID productId;
    
    @NotBlank(message = "URL is required")
    private String url;
    
    private String altText;
    
    @Size(max = 100, message = "Color name must not exceed 100 characters")
    private String colorName;
    
    @NotNull(message = "Display order is required")
    @Min(value = 1, message = "Display order must be between 1 and 6")
    @Max(value = 6, message = "Display order must be between 1 and 6")
    private Integer displayOrder;
    
    private Boolean isPrimary = false;


    // Constructors
    public ProductImageCreateDTO() {}

    // Getters and Setters
    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getAltText() {
        return altText;
    }

    public void setAltText(String altText) {
        this.altText = altText;
    }

    public String getColorName() {
        return colorName;
    }

    public void setColorName(String colorName) {
        this.colorName = colorName;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

}
