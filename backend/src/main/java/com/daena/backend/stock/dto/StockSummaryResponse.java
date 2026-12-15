package com.daena.backend.stock.dto;

import java.util.List;

/**
 * Per-product stock summary shown in the admin product list / detail view.
 */
public class StockSummaryResponse {

    private String productId;
    private String productName;
    private String productSlug;
    private Integer totalStock;           // sum of all variant stock_quantity
    private Integer availableVariants;    // variants where is_available = true
    private Integer outOfStockVariants;   // variants where stock_quantity = 0
    private List<VariantStockDetail> variants;

    public StockSummaryResponse() {}

    // ── Nested detail per variant ─────────────────────────────────────────

    public static class VariantStockDetail {
        private String variantId;
        private String size;
        private String color;
        private String colorHex;
        private String sku;
        private Integer stockQuantity;
        private Boolean isAvailable;

        public VariantStockDetail() {}

        public String getVariantId() { return variantId; }
        public void setVariantId(String variantId) { this.variantId = variantId; }

        public String getSize() { return size; }
        public void setSize(String size) { this.size = size; }

        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }

        public String getColorHex() { return colorHex; }
        public void setColorHex(String colorHex) { this.colorHex = colorHex; }

        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }

        public Integer getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

        public Boolean getIsAvailable() { return isAvailable; }
        public void setIsAvailable(Boolean isAvailable) { this.isAvailable = isAvailable; }
    }

    // ── Getters & Setters ─────────────────────────────────────────────────

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductSlug() { return productSlug; }
    public void setProductSlug(String productSlug) { this.productSlug = productSlug; }

    public Integer getTotalStock() { return totalStock; }
    public void setTotalStock(Integer totalStock) { this.totalStock = totalStock; }

    public Integer getAvailableVariants() { return availableVariants; }
    public void setAvailableVariants(Integer availableVariants) { this.availableVariants = availableVariants; }

    public Integer getOutOfStockVariants() { return outOfStockVariants; }
    public void setOutOfStockVariants(Integer outOfStockVariants) { this.outOfStockVariants = outOfStockVariants; }

    public List<VariantStockDetail> getVariants() { return variants; }
    public void setVariants(List<VariantStockDetail> variants) { this.variants = variants; }
}
