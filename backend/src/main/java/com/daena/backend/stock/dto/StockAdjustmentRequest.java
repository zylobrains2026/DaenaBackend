package com.daena.backend.stock.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for admin manual stock adjustment.
 * Sets the variant to an absolute quantity (not a delta).
 */
public class StockAdjustmentRequest {

    @NotNull(message = "newQuantity is required")
    @Min(value = 0, message = "newQuantity cannot be negative")
    private Integer newQuantity;

    /** One of: ADJUSTMENT, RESTOCK, AUDIT_RESET — defaults to ADJUSTMENT */
    private String reason = "ADJUSTMENT";

    /** Optional free-text explanation visible in inventory history */
    private String note;

    public StockAdjustmentRequest() {}

    public Integer getNewQuantity() { return newQuantity; }
    public void setNewQuantity(Integer newQuantity) { this.newQuantity = newQuantity; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
