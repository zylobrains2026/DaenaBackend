package com.daena.backend.stock.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response returned after a reserve or release operation on an order.
 */
public class ReserveReleaseResponse {

    private String orderId;
    private String orderNumber;
    private String operation;           // "reserve" or "release"
    private Boolean success;
    private List<MovementSummary> movements;
    private LocalDateTime processedAt;

    public ReserveReleaseResponse() {}

    public static class MovementSummary {
        private String variantId;
        private String variantDetails;
        private Integer delta;
        private Integer stockAfter;

        public MovementSummary() {}

        public String getVariantId() { return variantId; }
        public void setVariantId(String variantId) { this.variantId = variantId; }

        public String getVariantDetails() { return variantDetails; }
        public void setVariantDetails(String variantDetails) { this.variantDetails = variantDetails; }

        public Integer getDelta() { return delta; }
        public void setDelta(Integer delta) { this.delta = delta; }

        public Integer getStockAfter() { return stockAfter; }
        public void setStockAfter(Integer stockAfter) { this.stockAfter = stockAfter; }
    }

    // ── Getters & Setters ─────────────────────────────────────────────────

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }

    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }

    public List<MovementSummary> getMovements() { return movements; }
    public void setMovements(List<MovementSummary> movements) { this.movements = movements; }

    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}
