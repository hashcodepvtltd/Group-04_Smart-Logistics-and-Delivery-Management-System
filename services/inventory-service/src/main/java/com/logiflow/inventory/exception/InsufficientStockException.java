package com.logiflow.inventory.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String productId, int requested, int available) {
        super(String.format("Insufficient stock for product '%s'. Requested: %d, Available: %d", productId, requested, available));
    }

    public InsufficientStockException(String message) {
        super(message);
    }
}

