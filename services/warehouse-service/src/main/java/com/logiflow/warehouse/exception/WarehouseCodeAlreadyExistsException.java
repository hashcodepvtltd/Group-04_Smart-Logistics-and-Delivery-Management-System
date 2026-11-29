package com.logiflow.warehouse.exception;

public class WarehouseCodeAlreadyExistsException extends RuntimeException {
    public WarehouseCodeAlreadyExistsException(String message) {
        super(message);
    }
}
