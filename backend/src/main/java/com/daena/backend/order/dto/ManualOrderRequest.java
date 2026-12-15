package com.daena.backend.order.dto;

import java.math.BigDecimal;
import java.util.List;

public class ManualOrderRequest {

    private String email;
    private String password;         // only for new customers
    private List<ManualOrderItem> items;
    private String paymentMethod;    // cash | card | bank_transfer | other
    private String orderDate;        // ISO 8601 datetime (backdatable)
    private String notes;
    private Integer discountPercentage; // 0–100

    public static class ManualOrderItem {
        private String variantId;
        private String productId;
        private Integer quantity;
        private BigDecimal unitPrice;

        public String getVariantId() { return variantId; }
        public void setVariantId(String variantId) { this.variantId = variantId; }
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public List<ManualOrderItem> getItems() { return items; }
    public void setItems(List<ManualOrderItem> items) { this.items = items; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getOrderDate() { return orderDate; }
    public void setOrderDate(String orderDate) { this.orderDate = orderDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Integer getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(Integer discountPercentage) { this.discountPercentage = discountPercentage; }
}
