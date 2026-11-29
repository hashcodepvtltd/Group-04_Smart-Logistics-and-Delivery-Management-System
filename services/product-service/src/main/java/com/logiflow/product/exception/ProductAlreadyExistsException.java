package com.logiflow.product.exception;

public class ProductAlreadyExistsException extends RuntimeException {
    public ProductAlreadyExistsException(String message) {
        super(message);
    }

    public ProductAlreadyExistsException(String field, String value) {
        super(String.format("Product with %s '%s' already exists", field, value));
    }
}

