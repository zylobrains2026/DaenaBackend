package com.daena.backend.productCategory.DTO;

import jakarta.validation.constraints.*;
import java.util.UUID;

public class ProductVariantCreateDTO {

    @NotNull(message = "Product ID is required")
    private UUID productId;

    @NotBlank(message = "Size is required")
    @Size(max = 20, message = "Size must not exceed 20 characters")
    private String size;

    @NotBlank(message = "Color is required")
    @Size(max = 100, message = "Color must not exceed 100 characters")
    private String color;

    @NotBlank(message = "Color hex is required")
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color hex must be in format #RRGGBB")
    private String colorHex;

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity must be >= 0")
    private Integer stockQuantity;

    private Boolean isAvailable = true;

    @Min(value = 1, message = "Weight must be at least 1 gram")
    @Max(value = 20000, message = "Weight must not exceed 20,000 grams")
    private Integer weightGrams;

    @Size(max = 100, message = "SKU must not exceed 100 characters")
    private String sku;

    public ProductVariantCreateDTO() {}

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    public Boolean getIsAvailable() { return isAvailable; }
    public void setIsAvailable(Boolean isAvailable) { this.isAvailable = isAvailable; }

    public Integer getWeightGrams() { return weightGrams; }
    public void setWeightGrams(Integer weightGrams) { this.weightGrams = weightGrams; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
}
