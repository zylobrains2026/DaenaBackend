package com.daena.backend.stock.exception;

import java.util.List;

/**
 * Thrown when reserve_order_stock fails because a variant has insufficient stock.
 */
public class InsufficientStockException extends RuntimeException {

    private final List<String> errors;

    public InsufficientStockException(List<String> errors) {
        super("Insufficient stock: " + String.join("; ", errors));
        this.errors = errors;
    }

    public InsufficientStockException(String variantId) {
        super("Insufficient stock for variant: " + variantId);
        this.errors = List.of("Insufficient stock for variant: " + variantId);
    }

    public List<String> getErrors() {
        return errors;
    }
}
