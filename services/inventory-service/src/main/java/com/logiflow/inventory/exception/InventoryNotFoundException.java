package com.logiflow.inventory.exception;

public class InventoryNotFoundException extends RuntimeException {
    public InventoryNotFoundException(String productId) {
        super("Inventory record not found for product: " + productId);
    }
}

